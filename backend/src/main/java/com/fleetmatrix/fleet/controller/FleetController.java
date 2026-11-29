package com.fleetmatrix.fleet.controller;

import com.fleetmatrix.fleet.domain.MaintenanceRecord;
import com.fleetmatrix.fleet.domain.Vehicle;
import com.fleetmatrix.fleet.domain.VehicleDocument;
import com.fleetmatrix.fleet.dto.CreateMaintenanceRequest;
import com.fleetmatrix.fleet.dto.CreateVehicleDocumentRequest;
import com.fleetmatrix.fleet.dto.CreateVehicleRequest;
import com.fleetmatrix.fleet.dto.ExpiringDocumentResponse;
import com.fleetmatrix.fleet.dto.VehicleAvailabilityResponse;
import com.fleetmatrix.fleet.dto.VehicleResponse;
import com.fleetmatrix.fleet.service.FleetService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fleet")
public class FleetController {

    private final FleetService service;

    public FleetController(FleetService service) {
        this.service = service;
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER')")
    public ResponseEntity<VehicleResponse> registerVehicle(@Valid @RequestBody CreateVehicleRequest request) {
        VehicleResponse response = service.registerVehicle(request);
        return ResponseEntity.created(URI.create("/api/v1/fleet/vehicles/" + response.id())).body(response);
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<VehicleResponse> listVehicles() {
        return service.listVehicles();
    }

    @GetMapping("/vehicles/{id}")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public VehicleResponse getVehicle(@PathVariable UUID id) {
        return service.getVehicle(id);
    }

    @PatchMapping("/vehicles/{id}/availability")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public VehicleResponse setAvailability(@PathVariable UUID id, @RequestParam String status) {
        return service.setAvailability(id, status);
    }

    @GetMapping("/availability")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public VehicleAvailabilityResponse availabilitySummary() {
        return service.availabilitySummary();
    }

    @PostMapping("/vehicles/{id}/maintenance")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER')")
    public ResponseEntity<MaintenanceRecord> addMaintenance(@PathVariable UUID id,
                                                            @Valid @RequestBody CreateMaintenanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addMaintenance(id, request));
    }

    @GetMapping("/vehicles/{id}/maintenance")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','ANALYST','AUDITOR')")
    public List<MaintenanceRecord> maintenanceHistory(@PathVariable UUID id) {
        return service.maintenanceHistory(id);
    }

    @PostMapping("/vehicles/{id}/documents")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER')")
    public ResponseEntity<VehicleDocument> addDocument(@PathVariable UUID id,
                                                       @Valid @RequestBody CreateVehicleDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addDocument(id, request));
    }

    @GetMapping("/documents/expiring")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<ExpiringDocumentResponse> expiringDocuments(@RequestParam(defaultValue = "30") int days) {
        return service.expiringDocuments(days);
    }

    @PostMapping("/vehicles/{id}/assign-driver")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public Vehicle assignDriver(@PathVariable UUID id, @RequestParam UUID driverId) {
        return service.assignDriver(id, driverId);
    }
}
