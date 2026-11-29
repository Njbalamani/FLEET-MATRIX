package com.fleetmatrix.fleet.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
public class Vehicle extends BaseEntity {

    @Column(name = "registration_number", nullable = false, length = 40)
    private String registrationNumber;

    @Column(name = "vin", length = 80)
    private String vin;

    @Column(name = "make", length = 80)
    private String make;

    @Column(name = "model", length = 80)
    private String model;

    @Column(name = "vehicle_type", length = 40)
    private String vehicleType;

    @Column(name = "model_year")
    private Integer modelYear;

    @Column(name = "capacity_kg", precision = 12, scale = 2)
    private BigDecimal capacityKg;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "AVAILABLE";

    @Column(name = "current_driver_id", columnDefinition = "uuid")
    private UUID currentDriverId;

    @Column(name = "odometer_km", nullable = false, precision = 14, scale = 2)
    private BigDecimal odometerKm = BigDecimal.ZERO;

    @Column(name = "gps_device_id", length = 80)
    private String gpsDeviceId;
}
