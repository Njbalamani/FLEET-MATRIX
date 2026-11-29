package com.fleetmatrix.fleet.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.fleet.domain.MaintenanceRecord;
import com.fleetmatrix.fleet.domain.MaintenanceRecordRepository;
import com.fleetmatrix.fleet.domain.Vehicle;
import com.fleetmatrix.fleet.domain.VehicleDocument;
import com.fleetmatrix.fleet.domain.VehicleDocumentRepository;
import com.fleetmatrix.fleet.domain.VehicleRepository;
import com.fleetmatrix.fleet.dto.CreateMaintenanceRequest;
import com.fleetmatrix.fleet.dto.CreateVehicleDocumentRequest;
import com.fleetmatrix.fleet.dto.CreateVehicleRequest;
import com.fleetmatrix.fleet.dto.ExpiringDocumentResponse;
import com.fleetmatrix.fleet.dto.VehicleAvailabilityResponse;
import com.fleetmatrix.fleet.dto.VehicleResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FleetService {

    private static final Set<String> ALLOWED_STATUSES =
            Set.of("AVAILABLE", "IN_SERVICE", "ON_TRIP", "OUT_OF_SERVICE");

    private final VehicleRepository vehicleRepository;
    private final MaintenanceRecordRepository maintenanceRepository;
    private final VehicleDocumentRepository documentRepository;
    private final AuditService auditService;

    public FleetService(VehicleRepository vehicleRepository,
                        MaintenanceRecordRepository maintenanceRepository,
                        VehicleDocumentRepository documentRepository,
                        AuditService auditService) {
        this.vehicleRepository = vehicleRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.documentRepository = documentRepository;
        this.auditService = auditService;
    }

    public VehicleResponse registerVehicle(CreateVehicleRequest request) {
        if (vehicleRepository.findByRegistrationNumberIgnoreCase(request.registrationNumber()).isPresent()) {
            throw new ApiException(409, "Registration number is already registered");
        }
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber(request.registrationNumber().trim().toUpperCase(Locale.ROOT));
        vehicle.setVin(request.vin());
        vehicle.setMake(request.make());
        vehicle.setModel(request.model());
        vehicle.setVehicleType(request.vehicleType());
        vehicle.setModelYear(request.modelYear());
        vehicle.setCapacityKg(request.capacityKg());
        vehicle.setOdometerKm(request.odometerKm() == null ? BigDecimal.ZERO : request.odometerKm());
        vehicle.setGpsDeviceId(request.gpsDeviceId());
        vehicle.setStatus("AVAILABLE");
        Vehicle saved = vehicleRepository.save(vehicle);
        auditService.record("VEHICLE_REGISTERED", "Vehicle", saved.getId(),
                Map.of("registrationNumber", saved.getRegistrationNumber(), "status", saved.getStatus()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles() {
        return vehicleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicle(UUID id) {
        return toResponse(requireVehicle(id));
    }

    public VehicleResponse setAvailability(UUID id, String status) {
        String normalized = status == null ? null : status.trim().toUpperCase(Locale.ROOT);
        if (normalized == null || !ALLOWED_STATUSES.contains(normalized)) {
            throw new ApiException(400, "Invalid vehicle status");
        }
        Vehicle vehicle = requireVehicle(id);
        vehicle.setStatus(normalized);
        Vehicle saved = vehicleRepository.save(vehicle);
        auditService.record("VEHICLE_AVAILABILITY_CHANGED", "Vehicle", saved.getId(),
                Map.of("status", saved.getStatus()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public VehicleAvailabilityResponse availabilitySummary() {
        return new VehicleAvailabilityResponse(
                vehicleRepository.count(),
                vehicleRepository.countByStatus("AVAILABLE"),
                vehicleRepository.countByStatus("IN_SERVICE"),
                vehicleRepository.countByStatus("ON_TRIP"),
                vehicleRepository.countByStatus("OUT_OF_SERVICE"));
    }

    public MaintenanceRecord addMaintenance(UUID vehicleId, CreateMaintenanceRequest request) {
        requireVehicle(vehicleId);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicleId(vehicleId);
        record.setServiceType(request.serviceType().trim());
        record.setServiceDate(request.serviceDate());
        record.setNextDueDate(request.nextDueDate());
        record.setOdometerKm(request.odometerKm());
        record.setCost(request.cost());
        record.setCurrency(request.currency() == null || request.currency().isBlank()
                ? "USD" : request.currency().trim().toUpperCase(Locale.ROOT));
        record.setVendor(request.vendor());
        record.setNotes(request.notes());
        MaintenanceRecord saved = maintenanceRepository.save(record);
        auditService.record("MAINTENANCE_RECORDED", "MaintenanceRecord", saved.getId(),
                Map.of("vehicleId", vehicleId, "serviceType", saved.getServiceType()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceRecord> maintenanceHistory(UUID vehicleId) {
        requireVehicle(vehicleId);
        return maintenanceRepository.findByVehicleIdOrderByServiceDateDesc(vehicleId);
    }

    @Transactional(readOnly = true)
    public List<ExpiringDocumentResponse> expiringDocuments(int days) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(days);
        return documentRepository.findByExpiryDateBefore(cutoff).stream()
                .map(document -> new ExpiringDocumentResponse(
                        document.getId(),
                        document.getVehicleId(),
                        vehicleRepository.findById(document.getVehicleId())
                                .map(Vehicle::getRegistrationNumber)
                                .orElse(null),
                        document.getDocumentType(),
                        document.getDocumentNumber(),
                        document.getExpiryDate(),
                        ChronoUnit.DAYS.between(today, document.getExpiryDate())))
                .toList();
    }

    public VehicleDocument addDocument(UUID vehicleId, CreateVehicleDocumentRequest request) {
        requireVehicle(vehicleId);
        VehicleDocument document = new VehicleDocument();
        document.setVehicleId(vehicleId);
        document.setDocumentType(request.documentType().trim());
        document.setDocumentNumber(request.documentNumber());
        document.setIssuedDate(request.issuedDate());
        document.setExpiryDate(request.expiryDate());
        document.setReminderDays(request.reminderDays() == null ? 30 : request.reminderDays());
        VehicleDocument saved = documentRepository.save(document);
        auditService.record("VEHICLE_DOCUMENT_ADDED", "VehicleDocument", saved.getId(),
                Map.of("vehicleId", vehicleId, "documentType", saved.getDocumentType()));
        return saved;
    }

    public Vehicle assignDriver(UUID vehicleId, UUID driverId) {
        Vehicle vehicle = requireVehicle(vehicleId);
        vehicle.setCurrentDriverId(driverId);
        Vehicle saved = vehicleRepository.save(vehicle);
        auditService.record("VEHICLE_DRIVER_ASSIGNED", "Vehicle", saved.getId(),
                Map.of("driverId", driverId));
        return saved;
    }

    private Vehicle requireVehicle(UUID id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Vehicle not found"));
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getRegistrationNumber(), vehicle.getVin(),
                vehicle.getMake(), vehicle.getModel(), vehicle.getModelYear(), vehicle.getVehicleType(),
                vehicle.getCapacityKg(), vehicle.getOdometerKm(), vehicle.getStatus(),
                vehicle.getGpsDeviceId(), vehicle.getCurrentDriverId());
    }
}
