package com.fleetmatrix.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateTripExpenseRequest(
        UUID shipmentId,
        @NotBlank String category,
        String currency,
        String description,
        @NotNull BigDecimal amount,
        @NotNull LocalDate expenseDate) {
}
