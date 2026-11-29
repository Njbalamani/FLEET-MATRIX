package com.fleetmatrix.finance.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryCostRepository extends JpaRepository<DeliveryCost, UUID> {

    Optional<DeliveryCost> findByShipmentId(UUID shipmentId);
}
