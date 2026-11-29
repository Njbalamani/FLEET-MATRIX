package com.fleetmatrix.warehouse.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    Optional<InventoryItem> findByWarehouseIdAndSkuIgnoreCase(UUID warehouseId, String sku);

    List<InventoryItem> findByWarehouseId(UUID warehouseId);
}
