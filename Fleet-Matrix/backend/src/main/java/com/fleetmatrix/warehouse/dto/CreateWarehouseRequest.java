package com.fleetmatrix.warehouse.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateWarehouseRequest(
        @NotBlank String code,
        @NotBlank String name,
        String address,
        String city,
        String country,
        Double latitude,
        Double longitude,
        Integer capacityPallets) {
}
