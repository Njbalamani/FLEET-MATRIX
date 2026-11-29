package com.fleetmatrix.warehouse.controller;

import com.fleetmatrix.warehouse.domain.Dispatch;
import com.fleetmatrix.warehouse.domain.Handover;
import com.fleetmatrix.warehouse.domain.InventoryItem;
import com.fleetmatrix.warehouse.domain.Warehouse;
import com.fleetmatrix.warehouse.dto.CreateDispatchRequest;
import com.fleetmatrix.warehouse.dto.CreateHandoverRequest;
import com.fleetmatrix.warehouse.dto.CreateInventoryRequest;
import com.fleetmatrix.warehouse.dto.CreateWarehouseRequest;
import com.fleetmatrix.warehouse.dto.InventoryAvailabilityResponse;
import com.fleetmatrix.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService service;

    public WarehouseController(WarehouseService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<Warehouse> createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
        Warehouse warehouse = service.createWarehouse(request);
        return ResponseEntity.created(URI.create("/api/v1/warehouses/" + warehouse.getId())).body(warehouse);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<Warehouse> listWarehouses() {
        return service.listWarehouses();
    }

    @PostMapping("/{id}/inventory")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<InventoryItem> addInventory(@PathVariable UUID id,
                                                      @Valid @RequestBody CreateInventoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addInventory(id, request));
    }

    @GetMapping("/{id}/inventory")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<InventoryAvailabilityResponse> availability(@PathVariable UUID id) {
        return service.availability(id);
    }

    @PostMapping("/dispatches")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<Dispatch> scheduleDispatch(@Valid @RequestBody CreateDispatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.scheduleDispatch(request));
    }

    @GetMapping("/{id}/dispatches")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<Dispatch> listDispatches(@PathVariable UUID id) {
        return service.listDispatches(id);
    }

    @PostMapping("/dispatches/{dispatchId}/handover")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','WAREHOUSE_MANAGER','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<Handover> handover(@PathVariable UUID dispatchId,
                                             @Valid @RequestBody CreateHandoverRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.handover(dispatchId, request));
    }
}
