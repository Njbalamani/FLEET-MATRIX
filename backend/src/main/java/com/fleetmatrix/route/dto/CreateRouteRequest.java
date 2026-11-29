package com.fleetmatrix.route.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CreateRouteRequest(
        @NotNull Double originLat,
        @NotNull Double originLng,
        @Valid List<RouteStopRequest> stops) {
}
