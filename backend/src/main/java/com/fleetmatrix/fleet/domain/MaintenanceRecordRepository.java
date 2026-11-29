package com.fleetmatrix.fleet.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, UUID> {

    List<MaintenanceRecord> findByVehicleIdOrderByServiceDateDesc(UUID vehicleId);

    List<MaintenanceRecord> findByNextDueDateBefore(LocalDate date);
}
