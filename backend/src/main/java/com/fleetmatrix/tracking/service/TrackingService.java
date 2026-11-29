package com.fleetmatrix.tracking.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import com.fleetmatrix.tracking.domain.GpsReading;
import com.fleetmatrix.tracking.domain.GpsReadingRepository;
import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import com.fleetmatrix.tracking.dto.VehiclePositionResponse;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TrackingService {

    private static final String CACHE_PREFIX = "fleetmatrix:location:";
    private static final String SOURCE_SIMULATED = "SIMULATED";
    private static final String SOURCE_EXTERNAL = "EXTERNAL";

    private final GpsReadingRepository gpsReadingRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final KafkaTopics kafkaTopics;
    private final SimpMessagingTemplate messagingTemplate;

    public TrackingService(GpsReadingRepository gpsReadingRepository,
                           StringRedisTemplate redisTemplate,
                           ObjectMapper objectMapper,
                           KafkaEventPublisher kafkaEventPublisher,
                           KafkaTopics kafkaTopics,
                           SimpMessagingTemplate messagingTemplate) {
        this.gpsReadingRepository = gpsReadingRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.kafkaEventPublisher = kafkaEventPublisher;
        this.kafkaTopics = kafkaTopics;
        this.messagingTemplate = messagingTemplate;
    }

    public VehiclePositionResponse ingest(GpsReadingRequest request) {
        UUID tenantId = TenantContext.require();
        if (request == null || request.vehicleId() == null) {
            throw new ApiException(400, "Vehicle id is required");
        }
        validateCoordinates(request.latitude(), request.longitude());
        String source = normalizeSource(request.source());
        GpsReading reading = new GpsReading();
        reading.setTenantId(tenantId);
        reading.setVehicleId(request.vehicleId());
        reading.setLatitude(request.latitude());
        reading.setLongitude(request.longitude());
        reading.setSpeedKph(request.speedKph());
        reading.setHeading(request.heading());
        reading.setRecordedAt(request.recordedAt() == null ? Instant.now() : request.recordedAt());
        reading.setSource(source);
        GpsReading saved = gpsReadingRepository.save(reading);
        VehiclePositionResponse position = toPosition(saved);
        cachePosition(tenantId, position);
        publishPosition(tenantId, position);
        messagingTemplate.convertAndSend("/topic/tracking." + tenantId, position);
        return position;
    }

    @Transactional(readOnly = true)
    public VehiclePositionResponse latest(UUID vehicleId) {
        UUID tenantId = TenantContext.require();
        String cached = readCache(tenantId, vehicleId);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, VehiclePositionResponse.class);
            } catch (JsonProcessingException ex) {
                return findLatestInDatabase(vehicleId);
            }
        }
        return findLatestInDatabase(vehicleId);
    }

    @Transactional(readOnly = true)
    public List<VehiclePositionResponse> history(UUID vehicleId, Instant from, int limit) {
        if (vehicleId == null) {
            throw new ApiException(400, "Vehicle id is required");
        }
        int pageSize = Math.max(1, Math.min(limit, 500));
        PageRequest pageRequest = PageRequest.of(0, pageSize);
        List<GpsReading> readings = from == null
                ? gpsReadingRepository.findByVehicleIdOrderByRecordedAtDesc(vehicleId, pageRequest)
                : gpsReadingRepository.findByVehicleIdAndRecordedAtAfter(vehicleId, from);
        return readings.stream().limit(pageRequest.getPageSize()).map(this::toPosition).toList();
    }

    @Transactional(readOnly = true)
    public List<VehiclePositionResponse> latestVehicles() {
        Map<UUID, GpsReading> latestByVehicle = new HashMap<>();
        for (GpsReading reading : gpsReadingRepository.findAll()) {
            latestByVehicle.merge(reading.getVehicleId(), reading, (current, candidate) -> {
                Instant currentTime = current.getRecordedAt();
                Instant candidateTime = candidate.getRecordedAt();
                if (candidateTime != null && (currentTime == null || candidateTime.isAfter(currentTime))) {
                    return candidate;
                }
                return current;
            });
        }
        return latestByVehicle.values().stream()
                .sorted(Comparator.comparing(GpsReading::getVehicleId))
                .map(this::toPosition)
                .toList();
    }

    private VehiclePositionResponse findLatestInDatabase(UUID vehicleId) {
        if (vehicleId == null) {
            throw new ApiException(400, "Vehicle id is required");
        }
        return gpsReadingRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId)
                .map(this::toPosition)
                .orElseThrow(() -> new ApiException(404, "No GPS reading found for vehicle"));
    }

    private String cacheKey(UUID tenantId, UUID vehicleId) {
        return CACHE_PREFIX + tenantId + ":" + vehicleId;
    }

    private void cachePosition(UUID tenantId, VehiclePositionResponse position) {
        String json;
        try {
            json = objectMapper.writeValueAsString(position);
        } catch (JsonProcessingException ex) {
            throw new ApiException(500, "Unable to cache vehicle position");
        }
        ValueOperations<String, String> operations = redisTemplate.opsForValue();
        if (operations != null) {
            operations.set(cacheKey(tenantId, position.vehicleId()), json);
        }
    }

    private String readCache(UUID tenantId, UUID vehicleId) {
        ValueOperations<String, String> operations = redisTemplate.opsForValue();
        return operations == null ? null : operations.get(cacheKey(tenantId, vehicleId));
    }

    private void publishPosition(UUID tenantId, VehiclePositionResponse position) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("vehicleId", position.vehicleId());
        payload.put("latitude", position.latitude());
        payload.put("longitude", position.longitude());
        payload.put("speedKph", position.speedKph());
        payload.put("recordedAt", position.recordedAt());
        payload.put("source", position.source());
        payload.put("tenantId", tenantId);
        kafkaEventPublisher.publish(kafkaTopics.getTrackingUpdated(), "TRACKING_UPDATED",
                tenantId, position.vehicleId(), payload);
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) {
            throw new ApiException(400, "GPS source is required");
        }
        String normalized = source.trim().toUpperCase(Locale.ROOT);
        if (!SOURCE_SIMULATED.equals(normalized) && !SOURCE_EXTERNAL.equals(normalized)) {
            throw new ApiException(400, "Invalid GPS source");
        }
        return normalized;
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null || longitude == null || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new ApiException(400, "GPS coordinates are invalid");
        }
    }

    private VehiclePositionResponse toPosition(GpsReading reading) {
        return new VehiclePositionResponse(reading.getVehicleId(), reading.getLatitude(), reading.getLongitude(),
                reading.getSpeedKph(), reading.getHeading(), reading.getRecordedAt(), reading.getSource(),
                SOURCE_SIMULATED.equals(reading.getSource()));
    }
}
