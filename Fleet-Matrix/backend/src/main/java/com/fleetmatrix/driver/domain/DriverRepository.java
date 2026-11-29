package com.fleetmatrix.driver.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, UUID> {

    Optional<Driver> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<Driver> findByEmailIgnoreCase(String email);

    long countByStatus(String status);
}
