package com.fleetmatrix.shipment.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {

    Optional<Shipment> findByShipmentNumberIgnoreCase(String shipmentNumber);

    List<Shipment> findByStatus(String status);

    long countByStatus(String status);
}
