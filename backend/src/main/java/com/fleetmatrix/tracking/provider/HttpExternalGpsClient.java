package com.fleetmatrix.tracking.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@ConditionalOnProperty(name = "fleetmatrix.gps.mode", havingValue = "EXTERNAL")
public class HttpExternalGpsClient implements ExternalGpsClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;

    public HttpExternalGpsClient(RestClient.Builder builder,
                                 @Value("${fleetmatrix.gps.external-url:}") String baseUrl,
                                 @Value("${fleetmatrix.gps.external-api-key:}") String apiKey) {
        this.restClient = builder.build();
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override
    public GpsReadingRequest poll(UUID vehicleId) {
        if (baseUrl.isBlank() || vehicleId == null) {
            throw new ApiException(502, "External GPS provider unavailable");
        }
        try {
            String normalizedBase = baseUrl.endsWith("/")
                    ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromHttpUrl(normalizedBase + "/gps/" + vehicleId);
            if (!apiKey.isBlank()) {
                uriBuilder.queryParam("apiKey", apiKey);
            }
            JsonNode body = restClient.get()
                    .uri(uriBuilder.build().encode().toUriString())
                    .retrieve()
                    .body(JsonNode.class);
            return parse(vehicleId, body);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(502, "External GPS provider unavailable");
        }
    }

    private GpsReadingRequest parse(UUID vehicleId, JsonNode body) {
        if (body == null || !body.hasNonNull("latitude") || !body.hasNonNull("longitude")) {
            throw new ApiException(502, "External GPS provider unavailable");
        }
        double latitude = body.path("latitude").asDouble();
        double longitude = body.path("longitude").asDouble();
        BigDecimal speedKph = decimal(body, "speedKph");
        BigDecimal heading = decimal(body, "heading");
        Instant recordedAt = body.hasNonNull("recordedAt")
                ? Instant.parse(body.path("recordedAt").asText()) : Instant.now();
        return new GpsReadingRequest(vehicleId, latitude, longitude, speedKph, heading, recordedAt, "EXTERNAL");
    }

    private BigDecimal decimal(JsonNode body, String field) {
        return body.hasNonNull(field) ? body.path(field).decimalValue() : null;
    }
}
