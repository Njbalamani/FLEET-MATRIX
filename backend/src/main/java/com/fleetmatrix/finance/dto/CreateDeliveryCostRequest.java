package com.fleetmatrix.finance.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateDeliveryCostRequest(
        @NotNull UUID shipmentId,
        BigDecimal distanceKm,
        BigDecimal fuelCost,
        BigDecimal tollCost,
        BigDecimal laborCost,
        BigDecimal totalCost,
        String currency) {
}
