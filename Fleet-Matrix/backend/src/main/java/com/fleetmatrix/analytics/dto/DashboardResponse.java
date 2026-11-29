package com.fleetmatrix.analytics.dto;

public record DashboardResponse(
        FleetUtilizationResponse fleetUtilization,
        DeliveryPerformanceResponse deliveryPerformance,
        DriverPerformanceReportResponse driverPerformance,
        OperatingCostSummaryResponse operatingCosts,
        long activeAlertsCount) {
}
