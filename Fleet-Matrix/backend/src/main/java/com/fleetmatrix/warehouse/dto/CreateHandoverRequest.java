package com.fleetmatrix.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

public record CreateHandoverRequest(
        UUID shipmentId,
        Instant handedOverAt,
        @NotBlank String receivedBy,
        String notes) {
}
