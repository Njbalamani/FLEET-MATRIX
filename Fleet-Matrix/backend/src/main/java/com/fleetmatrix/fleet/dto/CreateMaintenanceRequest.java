package com.fleetmatrix.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateMaintenanceRequest(
        @NotBlank String serviceType,
        @NotNull LocalDate serviceDate,
        LocalDate nextDueDate,
        BigDecimal odometerKm,
        BigDecimal cost,
        String currency,
        String vendor,
        String notes) {
}
