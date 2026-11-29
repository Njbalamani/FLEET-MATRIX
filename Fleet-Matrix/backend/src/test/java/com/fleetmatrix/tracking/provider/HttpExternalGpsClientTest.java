package com.fleetmatrix.tracking.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class HttpExternalGpsClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void blankExternalUrlIsRejected() {
        HttpExternalGpsClient client = new HttpExternalGpsClient(RestClient.builder(), "  ", "key");

        ApiException exception = assertThrows(ApiException.class, () -> client.poll(UUID.randomUUID()));

        assertEquals(502, exception.getStatus());
        assertEquals("External GPS provider unavailable", exception.getMessage());
    }

    @Test
    void pollParsesExternalPosition() throws Exception {
        RestClient.Builder builder = mock(RestClient.Builder.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
        var body = objectMapper.readTree("{\"latitude\":40.7128,\"longitude\":-74.0060,"
                + "\"speedKph\":25.5,\"heading\":90.0,\"recordedAt\":\"2026-11-29T10:15:30Z\"}");
        when(builder.build().get().uri(anyString()).retrieve().body(com.fasterxml.jackson.databind.JsonNode.class))
                .thenReturn(body);
        HttpExternalGpsClient client = new HttpExternalGpsClient(builder, "https://gps.example.com/", "secret");
        UUID vehicleId = UUID.randomUUID();

        GpsReadingRequest request = client.poll(vehicleId);

        assertEquals(vehicleId, request.vehicleId());
        assertEquals(40.7128, request.latitude());
        assertEquals(new BigDecimal("25.5"), request.speedKph());
        assertEquals("EXTERNAL", request.source());
    }
}
