package com.fleetmatrix.driver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateLicenseRecordRequest(
        @NotBlank String licenseNumber,
        String issuingAuthority,
        String category,
        LocalDate issuedDate,
        @NotNull LocalDate expiryDate) {
}
