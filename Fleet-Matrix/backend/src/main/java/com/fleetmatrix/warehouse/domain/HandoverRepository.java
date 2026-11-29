package com.fleetmatrix.warehouse.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HandoverRepository extends JpaRepository<Handover, UUID> {

    Optional<Handover> findByShipmentId(UUID shipmentId);
}
