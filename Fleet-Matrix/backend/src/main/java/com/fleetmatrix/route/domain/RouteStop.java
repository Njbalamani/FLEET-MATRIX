package com.fleetmatrix.route.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "route_stops")
@Getter
@Setter
public class RouteStop extends BaseEntity {

    @Column(name = "route_id", nullable = false, columnDefinition = "uuid")
    private UUID routeId;

    @Column(name = "sequence", nullable = false)
    private Integer sequence;

    @Column(name = "shipment_id", columnDefinition = "uuid")
    private UUID shipmentId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "latitude", nullable = false)
    private Double latitude;

    @Column(name = "longitude", nullable = false)
    private Double longitude;

    @Column(name = "priority", nullable = false, length = 20)
    private String priority = "NORMAL";

    @Column(name = "eta", columnDefinition = "timestamptz")
    private Instant eta;

    @Column(name = "distance_from_previous_km", precision = 14, scale = 2)
    private BigDecimal distanceFromPreviousKm;
}
