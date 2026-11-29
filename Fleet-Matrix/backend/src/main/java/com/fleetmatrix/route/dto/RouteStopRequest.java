package com.fleetmatrix.route.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RouteStopRequest(
        UUID shipmentId,
        @NotNull String name,
        @NotNull Double latitude,
        @NotNull Double longitude,
        String priority) {
}
