package com.fleetmatrix.fleet.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleDocumentRepository extends JpaRepository<VehicleDocument, UUID> {

    List<VehicleDocument> findByVehicleIdOrderByExpiryDateAsc(UUID vehicleId);

    List<VehicleDocument> findByExpiryDateBefore(LocalDate date);
}
