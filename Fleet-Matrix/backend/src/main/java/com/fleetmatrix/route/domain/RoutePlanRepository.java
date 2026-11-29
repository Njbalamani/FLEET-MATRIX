package com.fleetmatrix.route.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutePlanRepository extends JpaRepository<RoutePlan, UUID> {

    Optional<RoutePlan> findByRouteNumberIgnoreCase(String routeNumber);
}
