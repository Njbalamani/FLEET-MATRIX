package com.fleetmatrix.shipment.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusUpdateRequest(
        @NotBlank String status,
        String location,
        Double latitude,
        Double longitude,
        String note) {
}
