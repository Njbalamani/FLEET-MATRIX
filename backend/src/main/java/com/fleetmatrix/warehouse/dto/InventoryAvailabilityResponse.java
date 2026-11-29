package com.fleetmatrix.warehouse.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record InventoryAvailabilityResponse(
        UUID warehouseId,
        String sku,
        String name,
        String unit,
        BigDecimal quantityOnHand,
        BigDecimal quantityReserved,
        BigDecimal quantityAvailable) {
}
