package com.fleetmatrix.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record CreateInventoryRequest(
        @NotBlank String sku,
        @NotBlank String name,
        String unit,
        BigDecimal quantityOnHand,
        BigDecimal quantityReserved) {
}
