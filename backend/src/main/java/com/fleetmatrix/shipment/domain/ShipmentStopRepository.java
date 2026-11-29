package com.fleetmatrix.shipment.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentStopRepository extends JpaRepository<ShipmentStop, UUID> {

    List<ShipmentStop> findByShipmentIdOrderBySequenceAsc(UUID shipmentId);

    List<ShipmentStop> findByStatus(String status);
}
