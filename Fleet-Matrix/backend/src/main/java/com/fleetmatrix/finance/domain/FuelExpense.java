package com.fleetmatrix.finance.domain;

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
@Table(name = "fuel_expenses")
@Getter
@Setter
@NoArgsConstructor
public class FuelExpense extends BaseEntity {

    @Column(name = "vehicle_id", columnDefinition = "uuid")
    private UUID vehicleId;

    @Column(name = "driver_id", columnDefinition = "uuid")
    private UUID driverId;

    @Column(name = "shipment_id", columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "liters", precision = 12, scale = 3)
    private BigDecimal liters;

    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "station", length = 160)
    private String station;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;
}
