package com.fleetmatrix.driver.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, UUID> {

    List<Shift> findByDriverIdOrderByStartTimeDesc(UUID driverId);
}
