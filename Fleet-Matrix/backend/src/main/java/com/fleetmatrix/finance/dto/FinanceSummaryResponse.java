package com.fleetmatrix.finance.dto;

import java.math.BigDecimal;

public record FinanceSummaryResponse(
        BigDecimal fuelTotal,
        BigDecimal tripTotal,
        BigDecimal deliveryCostTotal,
        BigDecimal invoiceTotal,
        BigDecimal paidTotal,
        String currency) {
}
