package com.fleetmatrix.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateVehicleDocumentRequest(
        @NotBlank String documentType,
        String documentNumber,
        LocalDate issuedDate,
        @NotNull LocalDate expiryDate,
        Integer reminderDays) {
}
