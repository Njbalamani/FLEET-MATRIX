package com.fleetmatrix.tracking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GpsReadingResponse(
        UUID id,
        UUID vehicleId,
        Double latitude,
        Double longitude,
        BigDecimal speedKph,
        BigDecimal heading,
        Instant recordedAt,
        String source) {
}
