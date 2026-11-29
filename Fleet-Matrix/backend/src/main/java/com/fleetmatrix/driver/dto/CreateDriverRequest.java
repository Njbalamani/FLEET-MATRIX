package com.fleetmatrix.driver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateDriverRequest(
        @NotBlank String employeeCode,
        @NotBlank String firstName,
        @NotBlank String lastName,
        String email,
        String phone,
        @NotBlank String licenseNumber,
        @NotNull LocalDate licenseExpiry,
        LocalDate joinedAt) {
}
