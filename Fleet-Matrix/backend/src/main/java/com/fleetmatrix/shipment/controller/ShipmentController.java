package com.fleetmatrix.shipment.controller;

import com.fleetmatrix.shipment.domain.ShipmentEvent;
import com.fleetmatrix.shipment.dto.CreateShipmentRequest;
import com.fleetmatrix.shipment.dto.ProofOfDeliveryRequest;
import com.fleetmatrix.shipment.dto.ShipmentResponse;
import com.fleetmatrix.shipment.dto.ShipmentTrackingResponse;
import com.fleetmatrix.shipment.dto.StatusUpdateRequest;
import com.fleetmatrix.shipment.service.ShipmentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shipments")
public class ShipmentController {

    private final ShipmentService service;

    public ShipmentController(ShipmentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<ShipmentResponse> createShipment(@Valid @RequestBody CreateShipmentRequest request) {
        ShipmentResponse response = service.createShipment(request);
        return ResponseEntity.created(URI.create("/api/v1/shipments/" + response.id())).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<ShipmentResponse> listShipments() {
        return service.listShipments();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public ShipmentResponse getShipment(@PathVariable UUID id) {
        return service.getShipment(id);
    }

    @GetMapping("/{id}/track")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR','DRIVER')")
    public ShipmentTrackingResponse track(@PathVariable UUID id) {
        return service.track(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public ShipmentResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody StatusUpdateRequest request) {
        return service.updateStatus(id, request);
    }

    @PostMapping("/{id}/proof-of-delivery")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public ShipmentResponse recordProofOfDelivery(@PathVariable UUID id,
                                                  @Valid @RequestBody ProofOfDeliveryRequest request) {
        return service.recordProofOfDelivery(id, request);
    }

    @GetMapping("/{id}/events")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<ShipmentEvent> events(@PathVariable UUID id) {
        return service.events(id);
    }
}
