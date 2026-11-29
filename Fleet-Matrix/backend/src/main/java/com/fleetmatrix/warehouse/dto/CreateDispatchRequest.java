package com.fleetmatrix.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record CreateDispatchRequest(
        @NotNull UUID warehouseId,
        @NotNull UUID shipmentId,
        @NotNull Instant scheduledAt) {
}
