package com.fleetmatrix.warehouse.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispatchRepository extends JpaRepository<Dispatch, UUID> {

    List<Dispatch> findByWarehouseIdOrderByScheduledAtAsc(UUID warehouseId);

    Optional<Dispatch> findByShipmentId(UUID shipmentId);
}
