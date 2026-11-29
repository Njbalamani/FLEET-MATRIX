package com.fleetmatrix.analytics.dto;

import java.math.BigDecimal;

public record FleetUtilizationResponse(
        long totalVehicles,
        long availableVehicles,
        long onTripVehicles,
        BigDecimal utilizationPercent) {
}
