package com.fleetmatrix.tracking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VehiclePositionResponse(
        UUID vehicleId,
        Double latitude,
        Double longitude,
        BigDecimal speedKph,
        BigDecimal heading,
        Instant recordedAt,
        String source,
        boolean simulated) {
}
