package com.fleetmatrix.finance.domain;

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
@Table(name = "delivery_costs")
@Getter
@Setter
@NoArgsConstructor
public class DeliveryCost extends BaseEntity {

    @Column(name = "shipment_id", nullable = false, columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "distance_km", precision = 14, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "fuel_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal fuelCost = BigDecimal.ZERO;

    @Column(name = "toll_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal tollCost = BigDecimal.ZERO;

    @Column(name = "labor_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal laborCost = BigDecimal.ZERO;

    @Column(name = "total_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";
}
