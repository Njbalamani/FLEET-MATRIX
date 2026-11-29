package com.fleetmatrix.driver.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LicenseRecordRepository extends JpaRepository<LicenseRecord, UUID> {

    List<LicenseRecord> findByDriverIdOrderByExpiryDateDesc(UUID driverId);

    List<LicenseRecord> findByExpiryDateBefore(LocalDate date);
}
