package com.fleetmatrix.driver.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DriverPerformanceResponse(
        UUID driverId,
        long completedAssignments,
        BigDecimal totalShiftHours,
        boolean licenseVerified) {
}
