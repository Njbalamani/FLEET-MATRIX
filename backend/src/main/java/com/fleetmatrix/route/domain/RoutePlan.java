package com.fleetmatrix.route.domain;

import com.fleetmatrix.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "routes")
@Getter
@Setter
public class RoutePlan extends BaseEntity {

    @Column(name = "route_number", nullable = false, length = 60)
    private String routeNumber;

    @Column(name = "origin_lat", nullable = false)
    private Double originLat;

    @Column(name = "origin_lng", nullable = false)
    private Double originLng;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PLANNED";

    @Column(name = "total_distance_km", precision = 14, scale = 2)
    private BigDecimal totalDistanceKm;

    @Column(name = "total_duration_min", precision = 14, scale = 2)
    private BigDecimal totalDurationMin;

    @Column(name = "optimized", nullable = false)
    private boolean optimized = true;
}
