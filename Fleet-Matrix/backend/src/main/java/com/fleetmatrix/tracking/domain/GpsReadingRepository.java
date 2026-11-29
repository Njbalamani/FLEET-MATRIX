package com.fleetmatrix.tracking.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GpsReadingRepository extends JpaRepository<GpsReading, UUID> {

    List<GpsReading> findByVehicleIdOrderByRecordedAtDesc(UUID vehicleId, Pageable pageable);

    Optional<GpsReading> findFirstByVehicleIdOrderByRecordedAtDesc(UUID vehicleId);

    List<GpsReading> findByVehicleIdAndRecordedAtAfter(UUID vehicleId, Instant recordedAt);
}
