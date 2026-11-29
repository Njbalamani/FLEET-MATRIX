package com.fleetmatrix.analytics.dto;

import java.math.BigDecimal;

public record DriverPerformanceReportResponse(
        long totalDrivers,
        long activeDrivers,
        long assignmentsCompleted,
        BigDecimal averageShiftHours) {
}
