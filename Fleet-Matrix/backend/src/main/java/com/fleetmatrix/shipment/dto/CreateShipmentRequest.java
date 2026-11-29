package com.fleetmatrix.shipment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateShipmentRequest(
        @NotBlank String origin,
        @NotBlank String destination,
        Instant pickupTime,
        Instant deliveryTime,
        String priority,
        BigDecimal weightKg,
        BigDecimal volumeM3,
        UUID driverId,
        UUID vehicleId,
        UUID warehouseId,
        List<@Valid StopRequest> stops) {
}
