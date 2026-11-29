package com.fleetmatrix.finance.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateFuelExpenseRequest(
        UUID vehicleId,
        UUID driverId,
        UUID shipmentId,
        BigDecimal liters,
        @NotNull BigDecimal amount,
        String currency,
        String station,
        @NotNull LocalDate expenseDate) {
}
