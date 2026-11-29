package com.fleetmatrix.shipment.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import com.fleetmatrix.shipment.domain.Shipment;
import com.fleetmatrix.shipment.domain.ShipmentEvent;
import com.fleetmatrix.shipment.domain.ShipmentEventRepository;
import com.fleetmatrix.shipment.domain.ShipmentRepository;
import com.fleetmatrix.shipment.domain.ShipmentStatus;
import com.fleetmatrix.shipment.domain.ShipmentStop;
import com.fleetmatrix.shipment.domain.ShipmentStopRepository;
import com.fleetmatrix.shipment.dto.CreateShipmentRequest;
import com.fleetmatrix.shipment.dto.ProofOfDeliveryRequest;
import com.fleetmatrix.shipment.dto.ShipmentResponse;
import com.fleetmatrix.shipment.dto.ShipmentTrackingResponse;
import com.fleetmatrix.shipment.dto.StatusUpdateRequest;
import com.fleetmatrix.shipment.dto.StopRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentStopRepository shipmentStopRepository;
    private final ShipmentEventRepository shipmentEventRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final KafkaTopics kafkaTopics;
    private final AuditService auditService;

    public ShipmentService(ShipmentRepository shipmentRepository,
                           ShipmentStopRepository shipmentStopRepository,
                           ShipmentEventRepository shipmentEventRepository,
                           KafkaEventPublisher kafkaEventPublisher,
                           KafkaTopics kafkaTopics,
                           AuditService auditService) {
        this.shipmentRepository = shipmentRepository;
        this.shipmentStopRepository = shipmentStopRepository;
        this.shipmentEventRepository = shipmentEventRepository;
        this.kafkaEventPublisher = kafkaEventPublisher;
        this.kafkaTopics = kafkaTopics;
        this.auditService = auditService;
    }

    public ShipmentResponse createShipment(CreateShipmentRequest request) {
        String origin = normalizeRequired(request.origin(), "Origin is required");
        String destination = normalizeRequired(request.destination(), "Destination is required");
        String shipmentNumber = generateShipmentNumber();
        if (shipmentRepository.findByShipmentNumberIgnoreCase(shipmentNumber).isPresent()) {
            throw new ApiException(409, "Shipment number is already in use");
        }
        Shipment shipment = new Shipment();
        shipment.setShipmentNumber(shipmentNumber);
        shipment.setOrigin(origin);
        shipment.setDestination(destination);
        shipment.setPickupTime(request.pickupTime());
        shipment.setDeliveryTime(request.deliveryTime());
        shipment.setPriority(request.priority() == null || request.priority().isBlank()
                ? "NORMAL" : request.priority().trim().toUpperCase(Locale.ROOT));
        shipment.setWeightKg(request.weightKg());
        shipment.setVolumeM3(request.volumeM3());
        shipment.setDriverId(request.driverId());
        shipment.setVehicleId(request.vehicleId());
        shipment.setWarehouseId(request.warehouseId());
        shipment.setStatus(ShipmentStatus.CREATED);
        Shipment saved = shipmentRepository.save(shipment);
        persistStops(saved.getId(), request.stops());
        Map<String, Object> details = new HashMap<>();
        details.put("shipmentNumber", saved.getShipmentNumber());
        details.put("status", saved.getStatus());
        auditService.record("SHIPMENT_CREATED", "Shipment", saved.getId(), details);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> listShipments() {
        return shipmentRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getShipment(UUID id) {
        return toResponse(requireShipment(id));
    }

    @Transactional(readOnly = true)
    public ShipmentTrackingResponse track(UUID id) {
        Shipment shipment = requireShipment(id);
        return new ShipmentTrackingResponse(toResponse(shipment),
                shipmentStopRepository.findByShipmentIdOrderBySequenceAsc(id),
                shipmentEventRepository.findByShipmentIdOrderByOccurredAtDesc(id));
    }

    public ShipmentResponse updateStatus(UUID id, StatusUpdateRequest request) {
        String status = ShipmentStatus.normalize(request.status());
        if (status == null) {
            throw new ApiException(400, "Status is required");
        }
        Shipment shipment = requireShipment(id);
        String previousStatus = shipment.getStatus();
        if (!ShipmentStatus.canTransition(previousStatus, status)) {
            throw new ApiException(409, "Invalid status transition from " + previousStatus + " to " + status);
        }
        Instant occurredAt = Instant.now();
        shipment.setStatus(status);
        Shipment saved = shipmentRepository.save(shipment);
        String location = normalizeLocation(request.location());
        persistEvent(saved.getId(), status, location, request.latitude(), request.longitude(), request.note(), occurredAt);
        publishStatusEvent(saved.getId(), status, previousStatus, location, occurredAt);
        Map<String, Object> details = new HashMap<>();
        details.put("status", status);
        details.put("previousStatus", previousStatus);
        details.put("location", location);
        auditService.record("SHIPMENT_STATUS_UPDATED", "Shipment", saved.getId(), details);
        return toResponse(saved);
    }

    public ShipmentResponse recordProofOfDelivery(UUID id, ProofOfDeliveryRequest request) {
        String documentUrl = normalizeRequired(request.documentUrl(), "Document URL is required");
        String signature = normalizeRequired(request.signature(), "Signature is required");
        Shipment shipment = requireShipment(id);
        String previousStatus = shipment.getStatus();
        if (!ShipmentStatus.canTransition(previousStatus, ShipmentStatus.DELIVERED)) {
            throw new ApiException(409, "Proof of delivery is not allowed from " + previousStatus);
        }
        Instant deliveredAt = request.deliveredAt() == null ? Instant.now() : request.deliveredAt();
        shipment.setPodDocumentUrl(documentUrl);
        shipment.setPodSignature(signature);
        shipment.setDeliveredAt(deliveredAt);
        shipment.setStatus(ShipmentStatus.DELIVERED);
        Shipment saved = shipmentRepository.save(shipment);
        persistEvent(saved.getId(), ShipmentStatus.DELIVERED, null, null, null,
                "Proof of delivery recorded", deliveredAt);
        publishStatusEvent(saved.getId(), ShipmentStatus.DELIVERED, previousStatus, null, deliveredAt);
        Map<String, Object> details = new HashMap<>();
        details.put("documentUrl", documentUrl);
        details.put("deliveredAt", deliveredAt);
        auditService.record("PROOF_OF_DELIVERY_RECORDED", "Shipment", saved.getId(), details);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ShipmentEvent> events(UUID id) {
        requireShipment(id);
        return shipmentEventRepository.findByShipmentIdOrderByOccurredAtDesc(id);
    }

    private void persistStops(UUID shipmentId, List<StopRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return;
        }
        List<ShipmentStop> stops = new ArrayList<>();
        int sequence = 1;
        for (StopRequest request : requests) {
            if (request == null) {
                throw new ApiException(400, "Stop location is required");
            }
            ShipmentStop stop = new ShipmentStop();
            stop.setShipmentId(shipmentId);
            stop.setSequence(sequence++);
            stop.setLocationName(normalizeRequired(request.locationName(), "Stop location is required"));
            stop.setLatitude(request.latitude());
            stop.setLongitude(request.longitude());
            stop.setStopType(request.stopType() == null || request.stopType().isBlank()
                    ? "DELIVERY" : request.stopType().trim().toUpperCase(Locale.ROOT));
            stop.setPlannedArrival(request.plannedArrival());
            stop.setStatus("PENDING");
            stops.add(stop);
        }
        shipmentStopRepository.saveAll(stops);
    }

    private ShipmentEvent persistEvent(UUID shipmentId, String status, String location, Double latitude,
                                       Double longitude, String note, Instant occurredAt) {
        ShipmentEvent event = new ShipmentEvent();
        event.setShipmentId(shipmentId);
        event.setStatus(status);
        event.setLocation(location);
        event.setLatitude(latitude);
        event.setLongitude(longitude);
        event.setNote(note);
        event.setOccurredAt(occurredAt);
        return shipmentEventRepository.save(event);
    }

    private void publishStatusEvent(UUID shipmentId, String status, String previousStatus,
                                    String location, Instant occurredAt) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("shipmentId", shipmentId);
        payload.put("status", status);
        payload.put("previousStatus", previousStatus);
        payload.put("location", location);
        payload.put("occurredAt", occurredAt);
        kafkaEventPublisher.publish(kafkaTopics.getShipmentStatus(), "SHIPMENT_STATUS_CHANGED",
                TenantContext.get().orElse(null), shipmentId, payload);
    }

    private Shipment requireShipment(UUID id) {
        if (id == null) {
            throw new ApiException(400, "Shipment id is required");
        }
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Shipment not found"));
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ApiException(400, message);
        }
        return value.trim();
    }

    private String normalizeLocation(String location) {
        if (location == null || location.isBlank()) {
            return null;
        }
        return location.trim();
    }

    private String generateShipmentNumber() {
        String shortUuid = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        return "SHP-" + shortUuid;
    }

    private ShipmentResponse toResponse(Shipment shipment) {
        return new ShipmentResponse(shipment.getId(), shipment.getShipmentNumber(), shipment.getOrigin(),
                shipment.getDestination(), shipment.getPickupTime(), shipment.getDeliveryTime(),
                shipment.getDeliveredAt(), shipment.getStatus(), shipment.getPriority(), shipment.getWeightKg(),
                shipment.getVolumeM3(), shipment.getDriverId(), shipment.getVehicleId(), shipment.getWarehouseId(),
                shipment.getPodDocumentUrl(), shipment.getPodSignature());
    }
}
