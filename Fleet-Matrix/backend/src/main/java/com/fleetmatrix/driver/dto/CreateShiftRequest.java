package com.fleetmatrix.driver.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateShiftRequest(
        @NotNull UUID driverId,
        Instant startTime,
        BigDecimal plannedHours) {
}
