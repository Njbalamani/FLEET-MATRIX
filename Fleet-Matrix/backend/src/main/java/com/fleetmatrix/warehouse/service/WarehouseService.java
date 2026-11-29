package com.fleetmatrix.warehouse.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.shipment.domain.ShipmentRepository;
import com.fleetmatrix.warehouse.domain.Dispatch;
import com.fleetmatrix.warehouse.domain.DispatchRepository;
import com.fleetmatrix.warehouse.domain.Handover;
import com.fleetmatrix.warehouse.domain.HandoverRepository;
import com.fleetmatrix.warehouse.domain.InventoryItem;
import com.fleetmatrix.warehouse.domain.InventoryItemRepository;
import com.fleetmatrix.warehouse.domain.Warehouse;
import com.fleetmatrix.warehouse.domain.WarehouseRepository;
import com.fleetmatrix.warehouse.dto.CreateDispatchRequest;
import com.fleetmatrix.warehouse.dto.CreateHandoverRequest;
import com.fleetmatrix.warehouse.dto.CreateInventoryRequest;
import com.fleetmatrix.warehouse.dto.CreateWarehouseRequest;
import com.fleetmatrix.warehouse.dto.InventoryAvailabilityResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final DispatchRepository dispatchRepository;
    private final HandoverRepository handoverRepository;
    private final ShipmentRepository shipmentRepository;
    private final AuditService auditService;

    public WarehouseService(WarehouseRepository warehouseRepository,
                            InventoryItemRepository inventoryItemRepository,
                            DispatchRepository dispatchRepository,
                            HandoverRepository handoverRepository,
                            ShipmentRepository shipmentRepository,
                            AuditService auditService) {
        this.warehouseRepository = warehouseRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.dispatchRepository = dispatchRepository;
        this.handoverRepository = handoverRepository;
        this.shipmentRepository = shipmentRepository;
        this.auditService = auditService;
    }

    public Warehouse createWarehouse(CreateWarehouseRequest request) {
        String code = normalizeRequired(request.code(), "Warehouse code is required");
        if (warehouseRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ApiException(409, "Warehouse code is already registered");
        }
        Warehouse warehouse = new Warehouse();
        warehouse.setCode(code.toUpperCase(Locale.ROOT));
        warehouse.setName(normalizeRequired(request.name(), "Warehouse name is required"));
        warehouse.setAddress(request.address());
        warehouse.setCity(request.city());
        warehouse.setCountry(request.country());
        warehouse.setLatitude(request.latitude());
        warehouse.setLongitude(request.longitude());
        warehouse.setCapacityPallets(request.capacityPallets());
        Warehouse saved = warehouseRepository.save(warehouse);
        Map<String, Object> details = new HashMap<>();
        details.put("code", saved.getCode());
        details.put("name", saved.getName());
        auditService.record("WAREHOUSE_CREATED", "Warehouse", saved.getId(), details);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Warehouse> listWarehouses() {
        return warehouseRepository.findAll();
    }

    public InventoryItem addInventory(UUID warehouseId, CreateInventoryRequest request) {
        Warehouse warehouse = requireWarehouse(warehouseId);
        String sku = normalizeRequired(request.sku(), "SKU is required");
        if (inventoryItemRepository.findByWarehouseIdAndSkuIgnoreCase(warehouseId, sku).isPresent()) {
            throw new ApiException(409, "SKU already exists for this warehouse");
        }
        InventoryItem item = new InventoryItem();
        item.setWarehouseId(warehouse.getId());
        item.setSku(sku.toUpperCase(Locale.ROOT));
        item.setName(normalizeRequired(request.name(), "Inventory name is required"));
        item.setUnit(request.unit() == null || request.unit().isBlank()
                ? "EA" : request.unit().trim().toUpperCase(Locale.ROOT));
        item.setQuantityOnHand(request.quantityOnHand() == null ? BigDecimal.ZERO : request.quantityOnHand());
        item.setQuantityReserved(request.quantityReserved() == null ? BigDecimal.ZERO : request.quantityReserved());
        InventoryItem saved = inventoryItemRepository.save(item);
        Map<String, Object> details = new HashMap<>();
        details.put("warehouseId", warehouseId);
        details.put("sku", saved.getSku());
        details.put("quantityOnHand", saved.getQuantityOnHand());
        auditService.record("INVENTORY_ADDED", "InventoryItem", saved.getId(), details);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<InventoryAvailabilityResponse> availability(UUID warehouseId) {
        requireWarehouse(warehouseId);
        return inventoryItemRepository.findByWarehouseId(warehouseId).stream()
                .map(this::toAvailability)
                .toList();
    }

    public Dispatch scheduleDispatch(CreateDispatchRequest request) {
        if (request.warehouseId() == null || request.shipmentId() == null || request.scheduledAt() == null) {
            throw new ApiException(400, "Warehouse, shipment and scheduled time are required");
        }
        requireWarehouse(request.warehouseId());
        requireShipment(request.shipmentId());
        if (dispatchRepository.findByShipmentId(request.shipmentId()).isPresent()) {
            throw new ApiException(409, "Dispatch already exists for this shipment");
        }
        Dispatch dispatch = new Dispatch();
        dispatch.setWarehouseId(request.warehouseId());
        dispatch.setShipmentId(request.shipmentId());
        dispatch.setScheduledAt(request.scheduledAt());
        dispatch.setStatus("SCHEDULED");
        Dispatch saved = dispatchRepository.save(dispatch);
        Map<String, Object> details = new HashMap<>();
        details.put("warehouseId", saved.getWarehouseId());
        details.put("shipmentId", saved.getShipmentId());
        details.put("scheduledAt", saved.getScheduledAt());
        auditService.record("DISPATCH_SCHEDULED", "Dispatch", saved.getId(), details);
        return saved;
    }

    public Handover handover(UUID dispatchId, CreateHandoverRequest request) {
        Dispatch dispatch = dispatchRepository.findById(dispatchId)
                .orElseThrow(() -> new ApiException(404, "Dispatch not found"));
        UUID shipmentId = request.shipmentId() == null ? dispatch.getShipmentId() : request.shipmentId();
        if (shipmentId == null) {
            throw new ApiException(400, "Shipment is required for handover");
        }
        if (dispatch.getShipmentId() != null && !dispatch.getShipmentId().equals(shipmentId)) {
            throw new ApiException(409, "Shipment does not match the dispatch");
        }
        Handover handover = new Handover();
        handover.setDispatchId(dispatch.getId());
        handover.setShipmentId(shipmentId);
        handover.setHandedOverAt(request.handedOverAt() == null ? Instant.now() : request.handedOverAt());
        handover.setReceivedBy(normalizeRequired(request.receivedBy(), "Received by is required"));
        handover.setNotes(request.notes());
        Handover saved = handoverRepository.save(handover);
        dispatch.setStatus("HANDED_OVER");
        dispatchRepository.save(dispatch);
        Map<String, Object> details = new HashMap<>();
        details.put("dispatchId", dispatchId);
        details.put("shipmentId", shipmentId);
        details.put("receivedBy", saved.getReceivedBy());
        auditService.record("HANDOVER_RECORDED", "Handover", saved.getId(), details);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Dispatch> listDispatches(UUID warehouseId) {
        requireWarehouse(warehouseId);
        return dispatchRepository.findByWarehouseIdOrderByScheduledAtAsc(warehouseId);
    }

    private Warehouse requireWarehouse(UUID id) {
        if (id == null) {
            throw new ApiException(400, "Warehouse id is required");
        }
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Warehouse not found"));
    }

    private void requireShipment(UUID id) {
        if (!shipmentRepository.existsById(id)) {
            throw new ApiException(404, "Shipment not found");
        }
    }

    private InventoryAvailabilityResponse toAvailability(InventoryItem item) {
        BigDecimal onHand = item.getQuantityOnHand() == null ? BigDecimal.ZERO : item.getQuantityOnHand();
        BigDecimal reserved = item.getQuantityReserved() == null ? BigDecimal.ZERO : item.getQuantityReserved();
        return new InventoryAvailabilityResponse(item.getWarehouseId(), item.getSku(), item.getName(),
                item.getUnit(), onHand, reserved, onHand.subtract(reserved));
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ApiException(400, message);
        }
        return value.trim();
    }
}
