package com.fleetmatrix.route.dto;

import com.fleetmatrix.route.domain.RouteStop;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RouteResponse(
        UUID id,
        String routeNumber,
        Double originLat,
        Double originLng,
        String status,
        BigDecimal totalDistanceKm,
        BigDecimal totalDurationMin,
        boolean optimized,
        List<RouteStop> stops) {
}
