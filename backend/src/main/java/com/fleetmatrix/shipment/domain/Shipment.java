package com.fleetmatrix.shipment.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shipments")
@Getter
@Setter
@NoArgsConstructor
public class Shipment extends BaseEntity {

    @Column(name = "shipment_number", nullable = false, length = 60)
    private String shipmentNumber;

    @Column(name = "origin", nullable = false, length = 160)
    private String origin;

    @Column(name = "destination", nullable = false, length = 160)
    private String destination;

    @Column(name = "pickup_time")
    private Instant pickupTime;

    @Column(name = "delivery_time")
    private Instant deliveryTime;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "CREATED";

    @Column(name = "priority", nullable = false, length = 20)
    private String priority = "NORMAL";

    @Column(name = "weight_kg", precision = 14, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "volume_m3", precision = 14, scale = 2)
    private BigDecimal volumeM3;

    @Column(name = "driver_id", columnDefinition = "uuid")
    private UUID driverId;

    @Column(name = "vehicle_id", columnDefinition = "uuid")
    private UUID vehicleId;

    @Column(name = "warehouse_id", columnDefinition = "uuid")
    private UUID warehouseId;

    @Column(name = "pod_document_url", length = 500)
    private String podDocumentUrl;

    @Column(name = "pod_signature", length = 500)
    private String podSignature;

    @Column(name = "delivered_at")
    private Instant deliveredAt;
}
