package com.fleetmatrix.driver.service;

import com.fleetmatrix.auth.security.AuthenticatedPrincipal;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.driver.domain.Driver;
import com.fleetmatrix.driver.domain.DriverAssignment;
import com.fleetmatrix.driver.domain.DriverAssignmentRepository;
import com.fleetmatrix.driver.domain.DriverRepository;
import com.fleetmatrix.driver.domain.LicenseRecord;
import com.fleetmatrix.driver.domain.LicenseRecordRepository;
import com.fleetmatrix.driver.domain.Shift;
import com.fleetmatrix.driver.domain.ShiftRepository;
import com.fleetmatrix.driver.dto.AssignDriverRequest;
import com.fleetmatrix.driver.dto.CreateDriverRequest;
import com.fleetmatrix.driver.dto.CreateLicenseRecordRequest;
import com.fleetmatrix.driver.dto.CreateShiftRequest;
import com.fleetmatrix.driver.dto.DriverPerformanceResponse;
import com.fleetmatrix.driver.dto.DriverResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DriverService {

    private final DriverRepository driverRepository;
    private final LicenseRecordRepository licenseRecordRepository;
    private final ShiftRepository shiftRepository;
    private final DriverAssignmentRepository assignmentRepository;
    private final AuditService auditService;

    public DriverService(DriverRepository driverRepository,
                         LicenseRecordRepository licenseRecordRepository,
                         ShiftRepository shiftRepository,
                         DriverAssignmentRepository assignmentRepository,
                         AuditService auditService) {
        this.driverRepository = driverRepository;
        this.licenseRecordRepository = licenseRecordRepository;
        this.shiftRepository = shiftRepository;
        this.assignmentRepository = assignmentRepository;
        this.auditService = auditService;
    }

    public DriverResponse createDriver(CreateDriverRequest request) {
        if (driverRepository.findByEmployeeCodeIgnoreCase(request.employeeCode()).isPresent()) {
            throw new ApiException(409, "Employee code is already registered");
        }
        Driver driver = new Driver();
        driver.setEmployeeCode(request.employeeCode().trim());
        driver.setFirstName(request.firstName().trim());
        driver.setLastName(request.lastName().trim());
        driver.setEmail(request.email());
        driver.setPhone(request.phone());
        driver.setLicenseNumber(request.licenseNumber().trim());
        driver.setLicenseExpiry(request.licenseExpiry());
        driver.setJoinedAt(request.joinedAt());
        driver.setStatus("ACTIVE");
        Driver saved = driverRepository.save(driver);
        auditService.record("DRIVER_CREATED", "Driver", saved.getId(),
                Map.of("employeeCode", saved.getEmployeeCode(), "status", saved.getStatus()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> listDrivers() {
        return driverRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DriverResponse getDriver(UUID id) {
        return toResponse(requireDriver(id));
    }

    public LicenseRecord createLicenseRecord(UUID driverId, CreateLicenseRecordRequest request) {
        requireDriver(driverId);
        LicenseRecord record = new LicenseRecord();
        record.setDriverId(driverId);
        record.setLicenseNumber(request.licenseNumber().trim());
        record.setIssuingAuthority(request.issuingAuthority());
        record.setCategory(request.category());
        record.setIssuedDate(request.issuedDate());
        record.setExpiryDate(request.expiryDate());
        record.setVerified(false);
        LicenseRecord saved = licenseRecordRepository.save(record);
        auditService.record("LICENSE_RECORD_CREATED", "LicenseRecord", saved.getId(),
                Map.of("driverId", driverId, "licenseNumber", saved.getLicenseNumber()));
        return saved;
    }

    public LicenseRecord verifyLicense(UUID licenseId) {
        LicenseRecord record = licenseRecordRepository.findById(licenseId)
                .orElseThrow(() -> new ApiException(404, "License record not found"));
        record.setVerified(true);
        record.setVerifiedAt(Instant.now());
        record.setVerifiedBy(currentEmail().orElse("system"));
        LicenseRecord saved = licenseRecordRepository.save(record);
        auditService.record("LICENSE_VERIFIED", "LicenseRecord", saved.getId(),
                Map.of("driverId", saved.getDriverId(), "verifiedBy", saved.getVerifiedBy()));
        return saved;
    }

    public Shift startShift(CreateShiftRequest request) {
        Driver driver = requireDriver(request.driverId());
        Shift shift = new Shift();
        shift.setDriverId(driver.getId());
        shift.setStartTime(request.startTime() == null ? Instant.now() : request.startTime());
        shift.setStatus("ACTIVE");
        shift.setPlannedHours(request.plannedHours());
        Shift saved = shiftRepository.save(shift);
        auditService.record("SHIFT_STARTED", "Shift", saved.getId(),
                Map.of("driverId", saved.getDriverId(), "status", saved.getStatus()));
        return saved;
    }

    public Shift endShift(UUID shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new ApiException(404, "Shift not found"));
        Instant endTime = Instant.now();
        Duration duration = Duration.between(shift.getStartTime(), endTime);
        shift.setEndTime(endTime);
        shift.setActualHours(BigDecimal.valueOf(duration.toMillis(), 3)
                .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP));
        shift.setStatus("COMPLETED");
        Shift saved = shiftRepository.save(shift);
        auditService.record("SHIFT_ENDED", "Shift", saved.getId(),
                Map.of("driverId", saved.getDriverId(), "status", saved.getStatus()));
        return saved;
    }

    public DriverAssignment assign(AssignDriverRequest request) {
        String email = currentEmail()
                .orElseThrow(() -> new ApiException(400, "Authenticated driver email is required"));
        Driver driver = driverRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(400, "No driver found for the authenticated user"));
        DriverAssignment assignment = new DriverAssignment();
        assignment.setDriverId(driver.getId());
        assignment.setVehicleId(request.vehicleId());
        assignment.setShipmentId(request.shipmentId());
        assignment.setAssignedAt(Instant.now());
        assignment.setStatus("ASSIGNED");
        DriverAssignment saved = assignmentRepository.save(assignment);
        auditService.record("DRIVER_ASSIGNED", "DriverAssignment", saved.getId(),
                Map.of("driverId", saved.getDriverId(), "status", saved.getStatus()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<DriverAssignment> assignmentsForDriver(UUID driverId) {
        requireDriver(driverId);
        return assignmentRepository.findByDriverIdOrderByAssignedAtDesc(driverId);
    }

    @Transactional(readOnly = true)
    public DriverPerformanceResponse performance(UUID driverId) {
        requireDriver(driverId);
        long completed = assignmentRepository.findByDriverIdOrderByAssignedAtDesc(driverId).stream()
                .filter(assignment -> "COMPLETED".equalsIgnoreCase(assignment.getStatus()))
                .count();
        BigDecimal totalHours = shiftRepository.findByDriverIdOrderByStartTimeDesc(driverId).stream()
                .map(Shift::getActualHours)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean verified = licenseRecordRepository.findByDriverIdOrderByExpiryDateDesc(driverId).stream()
                .findFirst()
                .map(LicenseRecord::isVerified)
                .orElse(false);
        return new DriverPerformanceResponse(driverId, completed, totalHours, verified);
    }

    private Driver requireDriver(UUID id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Driver not found"));
    }

    private Optional<String> currentEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedPrincipal principal) {
            return Optional.ofNullable(principal.email());
        }
        return Optional.empty();
    }

    private DriverResponse toResponse(Driver driver) {
        return new DriverResponse(driver.getId(), driver.getEmployeeCode(), driver.getFirstName(),
                driver.getLastName(), driver.getEmail(), driver.getPhone(), driver.getLicenseNumber(),
                driver.getLicenseExpiry(), driver.getStatus(), driver.getJoinedAt());
    }
}
