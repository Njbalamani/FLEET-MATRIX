package com.fleetmatrix.fleet.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "maintenance_records")
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceRecord extends BaseEntity {

    @Column(name = "vehicle_id", nullable = false, columnDefinition = "uuid")
    private UUID vehicleId;

    @Column(name = "service_type", nullable = false, length = 60)
    private String serviceType;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Column(name = "odometer_km", precision = 14, scale = 2)
    private BigDecimal odometerKm;

    @Column(name = "cost", precision = 14, scale = 2)
    private BigDecimal cost;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "vendor", length = 120)
    private String vendor;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;
}
