package com.fleetmatrix.route.controller;

import com.fleetmatrix.route.dto.CreateRouteRequest;
import com.fleetmatrix.route.dto.EtaResponse;
import com.fleetmatrix.route.dto.RouteResponse;
import com.fleetmatrix.route.provider.RoutePoint;
import com.fleetmatrix.route.provider.RouteResult;
import com.fleetmatrix.route.service.RouteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/routes")
public class RouteController {

    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<RouteResponse> createRoute(@Valid @RequestBody CreateRouteRequest request) {
        RouteResponse response = service.createRoute(request);
        return ResponseEntity.created(URI.create("/api/v1/routes/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','ANALYST','AUDITOR')")
    public RouteResponse getRoute(@PathVariable UUID id) {
        return service.getRoute(id);
    }

    @PostMapping("/optimize")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public RouteResult optimize(@RequestBody List<RoutePoint> points) {
        return service.optimize(points);
    }

    @PostMapping("/from-shipments")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public RouteResponse planFromShipments(@RequestBody List<UUID> shipmentIds) {
        return service.planFromShipments(shipmentIds);
    }

    @GetMapping("/{id}/eta")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','ANALYST','AUDITOR')")
    public EtaResponse eta(@PathVariable UUID id, @RequestParam("stop") int stop) {
        return service.eta(id, stop);
    }
}
