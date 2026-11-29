package com.fleetmatrix.shipment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ShipmentResponse(
        UUID id,
        String shipmentNumber,
        String origin,
        String destination,
        Instant pickupTime,
        Instant deliveryTime,
        Instant deliveredAt,
        String status,
        String priority,
        BigDecimal weightKg,
        BigDecimal volumeM3,
        UUID driverId,
        UUID vehicleId,
        UUID warehouseId,
        String podDocumentUrl,
        String podSignature) {
}
