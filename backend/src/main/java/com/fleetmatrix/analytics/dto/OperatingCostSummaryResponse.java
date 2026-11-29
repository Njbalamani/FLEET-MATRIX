package com.fleetmatrix.analytics.dto;

import java.math.BigDecimal;

public record OperatingCostSummaryResponse(
        BigDecimal fuelTotal,
        BigDecimal tripTotal,
        BigDecimal deliveryCostTotal,
        BigDecimal invoiceTotal,
        String currency) {
}
