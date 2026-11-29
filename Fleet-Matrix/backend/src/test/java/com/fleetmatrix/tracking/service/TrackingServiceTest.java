package com.fleetmatrix.tracking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import com.fleetmatrix.tracking.domain.GpsReading;
import com.fleetmatrix.tracking.domain.GpsReadingRepository;
import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import com.fleetmatrix.tracking.dto.VehiclePositionResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class TrackingServiceTest {

    @Mock
    private GpsReadingRepository gpsReadingRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private KafkaEventPublisher kafkaEventPublisher;

    @Mock
    private KafkaTopics kafkaTopics;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private TrackingService service;

    @BeforeEach
    void setUp() {
        service = new TrackingService(gpsReadingRepository, redisTemplate, objectMapper,
                kafkaEventPublisher, kafkaTopics, messagingTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void ingestRejectsOutOfRangeCoordinates() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.set(tenantId);
        GpsReadingRequest request = new GpsReadingRequest(UUID.randomUUID(), 100.0, -74.0,
                BigDecimal.ONE, BigDecimal.ZERO, Instant.now(), "SIMULATED");

        ApiException exception = assertThrows(ApiException.class, () -> service.ingest(request));

        assertEquals(400, exception.getStatus());
        verify(gpsReadingRepository, never()).save(any(GpsReading.class));
        verify(kafkaEventPublisher, never()).publish(anyString(), anyString(), any(), any(), any(Map.class));
    }

    @Test
    void ingestRejectsUnknownSource() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.set(tenantId);
        GpsReadingRequest request = new GpsReadingRequest(UUID.randomUUID(), 40.7, -74.0,
                BigDecimal.ONE, BigDecimal.ZERO, Instant.now(), "UNKNOWN_DEVICE");

        ApiException exception = assertThrows(ApiException.class, () -> service.ingest(request));

        assertEquals(400, exception.getStatus());
        assertEquals("Invalid GPS source", exception.getMessage());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ingestPublishesKafkaEventAndBroadcastsPosition() {
        UUID tenantId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID readingId = UUID.randomUUID();
        Instant recordedAt = Instant.parse("2026-11-29T10:15:30Z");
        TenantContext.set(tenantId);
        GpsReadingRequest request = new GpsReadingRequest(vehicleId, 40.7128, -74.0060,
                new BigDecimal("35.50"), new BigDecimal("90.00"), recordedAt, "external");
        when(gpsReadingRepository.save(any(GpsReading.class))).thenAnswer(invocation -> {
            GpsReading reading = invocation.getArgument(0);
            reading.setId(readingId);
            return reading;
        });
        when(kafkaTopics.getTrackingUpdated()).thenReturn("tracking-updated");

        VehiclePositionResponse response = service.ingest(request);

        assertEquals(vehicleId, response.vehicleId());
        assertEquals("EXTERNAL", response.source());
        assertFalse(response.simulated());
        assertEquals(recordedAt, response.recordedAt());
        ArgumentCaptor<Map<String, Object>> payloadCaptor = ArgumentCaptor.forClass(Map.class);
        verify(kafkaEventPublisher).publish(eq("tracking-updated"), eq("TRACKING_UPDATED"), eq(tenantId),
                eq(vehicleId), payloadCaptor.capture());
        Map<String, Object> payload = payloadCaptor.getValue();
        assertEquals(40.7128, (Double) payload.get("latitude"));
        assertEquals(-74.0060, (Double) payload.get("longitude"));
        assertEquals(tenantId, payload.get("tenantId"));
        assertEquals("EXTERNAL", payload.get("source"));
        verify(valueOperations).set(eq("fleetmatrix:location:" + tenantId + ":" + vehicleId), anyString());
        verify(messagingTemplate).convertAndSend(eq("/topic/tracking." + tenantId),
                any(VehiclePositionResponse.class));
    }

    @Test
    void latestReadsCachedPositionBeforeDatabase() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        TenantContext.set(tenantId);
        VehiclePositionResponse cached = new VehiclePositionResponse(vehicleId, 40.5, -73.5,
                BigDecimal.TEN, BigDecimal.ZERO, Instant.now(), "SIMULATED", true);
        String cachedJson = objectMapper.writeValueAsString(cached);
        when(valueOperations.get("fleetmatrix:location:" + tenantId + ":" + vehicleId))
                .thenReturn(cachedJson);

        VehiclePositionResponse response = service.latest(vehicleId);

        assertEquals(vehicleId, response.vehicleId());
        assertTrue(response.simulated());
        verify(gpsReadingRepository, never()).findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
    }

    @Test
    void historyUsesPageableRepositoryQuery() {
        UUID vehicleId = UUID.randomUUID();
        GpsReading reading = new GpsReading();
        reading.setVehicleId(vehicleId);
        reading.setLatitude(40.7);
        reading.setLongitude(-74.0);
        reading.setRecordedAt(Instant.now());
        reading.setSource("SIMULATED");
        when(gpsReadingRepository.findByVehicleIdOrderByRecordedAtDesc(eq(vehicleId), any(Pageable.class)))
                .thenReturn(List.of(reading));

        List<VehiclePositionResponse> history = service.history(vehicleId, null, 25);

        assertEquals(1, history.size());
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(gpsReadingRepository).findByVehicleIdOrderByRecordedAtDesc(eq(vehicleId), pageableCaptor.capture());
        assertEquals(25, pageableCaptor.getValue().getPageSize());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        verify(gpsReadingRepository, never()).findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
    }

    @Test
    void latestFallsBackToDatabaseWhenCacheMisses() {
        UUID tenantId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        TenantContext.set(tenantId);
        GpsReading reading = new GpsReading();
        reading.setVehicleId(vehicleId);
        reading.setLatitude(41.0);
        reading.setLongitude(-74.1);
        reading.setRecordedAt(Instant.now());
        reading.setSource("EXTERNAL");
        when(gpsReadingRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId))
                .thenReturn(Optional.of(reading));

        VehiclePositionResponse response = service.latest(vehicleId);

        assertEquals(41.0, response.latitude());
        assertEquals("EXTERNAL", response.source());
    }
}
