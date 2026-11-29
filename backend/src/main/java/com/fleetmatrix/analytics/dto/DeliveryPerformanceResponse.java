package com.fleetmatrix.analytics.dto;

import java.math.BigDecimal;

public record DeliveryPerformanceResponse(
        long totalShipments,
        long delivered,
        BigDecimal successRatePercent,
        BigDecimal averageDeliveryDurationHours,
        BigDecimal averageCostPerDelivery) {
}
