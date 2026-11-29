package com.fleetmatrix.driver.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "driver_assignments")
@Getter
@Setter
@NoArgsConstructor
public class DriverAssignment extends BaseEntity {

    @Column(name = "driver_id", nullable = false, columnDefinition = "uuid")
    private UUID driverId;

    @Column(name = "vehicle_id", columnDefinition = "uuid")
    private UUID vehicleId;

    @Column(name = "shipment_id", columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ASSIGNED";
}
