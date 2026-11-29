package com.fleetmatrix.fleet.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ExpiringDocumentResponse(
        UUID documentId,
        UUID vehicleId,
        String registrationNumber,
        String documentType,
        String documentNumber,
        LocalDate expiryDate,
        long daysUntilExpiry) {
}
