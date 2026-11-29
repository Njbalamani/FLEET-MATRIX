package com.fleetmatrix.shipment.domain;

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
@Table(name = "shipment_stops")
@Getter
@Setter
@NoArgsConstructor
public class ShipmentStop extends BaseEntity {

    @Column(name = "shipment_id", nullable = false, columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "sequence", nullable = false)
    private Integer sequence;

    @Column(name = "location_name", nullable = false, length = 200)
    private String locationName;

    @Column(name = "stop_type", nullable = false, length = 20)
    private String stopType = "DELIVERY";

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "planned_arrival")
    private Instant plannedArrival;

    @Column(name = "actual_arrival")
    private Instant actualArrival;
}
