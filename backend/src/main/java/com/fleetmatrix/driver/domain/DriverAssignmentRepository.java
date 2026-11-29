package com.fleetmatrix.driver.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, UUID> {

    List<DriverAssignment> findByDriverIdOrderByAssignedAtDesc(UUID driverId);

    List<DriverAssignment> findByVehicleIdOrderByAssignedAtDesc(UUID vehicleId);
}
