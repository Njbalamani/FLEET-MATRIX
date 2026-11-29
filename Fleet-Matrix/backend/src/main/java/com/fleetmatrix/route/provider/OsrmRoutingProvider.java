package com.fleetmatrix.route.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fleetmatrix.common.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@ConditionalOnProperty(name = "fleetmatrix.routing.provider", havingValue = "OSRM", matchIfMissing = true)
public class OsrmRoutingProvider implements RoutingProvider {

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;

    public OsrmRoutingProvider(RestClient.Builder builder,
                               @Value("${fleetmatrix.routing.base-url}") String baseUrl,
                               @Value("${fleetmatrix.routing.api-key:}") String apiKey) {
        this.restClient = builder.build();
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override
    public RouteResult route(List<RoutePoint> points) {
        if (points == null || points.size() < 2) {
            return new RouteResult(0.0, 0.0, List.of());
        }
        try {
            String coordinates = coordinates(points);
            UriComponentsBuilder uriBuilder = UriComponentsBuilder
                    .fromHttpUrl(baseUrl + "/route/v1/driving/" + coordinates)
                    .queryParam("overview", "false")
                    .queryParam("steps", "false");
            if (!apiKey.isBlank()) {
                uriBuilder.queryParam("api_key", apiKey);
            }
            JsonNode root = restClient.get()
                    .uri(uriBuilder.build().encode().toUriString())
                    .retrieve()
                    .body(JsonNode.class);
            return parse(root, points);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(502, "Routing provider unavailable");
        }
    }

    private RouteResult parse(JsonNode root, List<RoutePoint> points) {
        if (root == null || !"Ok".equalsIgnoreCase(root.path("code").asText())
                || !root.path("routes").isArray() || root.path("routes").size() == 0) {
            throw new ApiException(502, "Routing provider unavailable");
        }
        JsonNode route = root.path("routes").get(0);
        JsonNode legsNode = route.path("legs");
        JsonNode waypointsNode = root.path("waypoints");
        List<RouteLeg> legs = new ArrayList<>();
        double totalDistance = 0.0;
        double totalDuration = 0.0;
        if (legsNode.isArray()) {
            for (int i = 0; i < legsNode.size(); i++) {
                JsonNode legNode = legsNode.get(i);
                double distanceKm = legNode.path("distance").asDouble(0.0) / 1000.0;
                double durationMin = legNode.path("duration").asDouble(0.0) / 60.0;
                double latitude = points.get(Math.min(i + 1, points.size() - 1)).latitude();
                double longitude = points.get(Math.min(i + 1, points.size() - 1)).longitude();
                if (waypointsNode.isArray() && waypointsNode.size() > i + 1
                        && waypointsNode.get(i + 1).path("location").isArray()
                        && waypointsNode.get(i + 1).path("location").size() >= 2) {
                    longitude = waypointsNode.get(i + 1).path("location").get(0).asDouble();
                    latitude = waypointsNode.get(i + 1).path("location").get(1).asDouble();
                }
                legs.add(new RouteLeg(distanceKm, durationMin, latitude, longitude));
                totalDistance += distanceKm;
                totalDuration += durationMin;
            }
        }
        if (route.hasNonNull("distance")) {
            totalDistance = route.path("distance").asDouble(0.0) / 1000.0;
        }
        if (route.hasNonNull("duration")) {
            totalDuration = route.path("duration").asDouble(0.0) / 60.0;
        }
        return new RouteResult(totalDistance, totalDuration, legs);
    }

    private String coordinates(List<RoutePoint> points) {
        StringBuilder builder = new StringBuilder();
        for (RoutePoint point : points) {
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(String.format(Locale.ROOT, "%.6f,%.6f", point.longitude(), point.latitude()));
        }
        return builder.toString();
    }

    private String normalizeBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new ApiException(502, "Routing provider unavailable");
        }
        String trimmed = value.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }
}
