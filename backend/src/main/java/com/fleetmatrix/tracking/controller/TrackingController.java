package com.fleetmatrix.tracking.controller;

import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import com.fleetmatrix.tracking.dto.VehiclePositionResponse;
import com.fleetmatrix.tracking.service.TrackingService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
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
@RequestMapping("/api/v1/tracking")
public class TrackingController {

    private final TrackingService service;

    public TrackingController(TrackingService service) {
        this.service = service;
    }

    @PostMapping("/readings")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public ResponseEntity<VehiclePositionResponse> ingest(@Valid @RequestBody GpsReadingRequest request) {
        VehiclePositionResponse response = service.ingest(request);
        return ResponseEntity.created(URI.create("/api/v1/tracking/" + response.vehicleId() + "/latest"))
                .body(response);
    }

    @GetMapping("/{vehicleId}/latest")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','ANALYST','AUDITOR')")
    public VehiclePositionResponse latest(@PathVariable UUID vehicleId) {
        return service.latest(vehicleId);
    }

    @GetMapping("/{vehicleId}/history")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','ANALYST','AUDITOR')")
    public List<VehiclePositionResponse> history(@PathVariable UUID vehicleId,
                                                 @RequestParam(required = false) Instant from,
                                                 @RequestParam(defaultValue = "100") int limit) {
        return service.history(vehicleId, from, limit);
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','ANALYST','AUDITOR')")
    public List<VehiclePositionResponse> vehicles() {
        return service.latestVehicles();
    }
}
