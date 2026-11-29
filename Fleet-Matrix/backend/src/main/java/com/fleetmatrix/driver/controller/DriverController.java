package com.fleetmatrix.driver.controller;

import com.fleetmatrix.driver.domain.DriverAssignment;
import com.fleetmatrix.driver.domain.LicenseRecord;
import com.fleetmatrix.driver.domain.Shift;
import com.fleetmatrix.driver.dto.AssignDriverRequest;
import com.fleetmatrix.driver.dto.CreateDriverRequest;
import com.fleetmatrix.driver.dto.CreateLicenseRecordRequest;
import com.fleetmatrix.driver.dto.CreateShiftRequest;
import com.fleetmatrix.driver.dto.DriverPerformanceResponse;
import com.fleetmatrix.driver.dto.DriverResponse;
import com.fleetmatrix.driver.service.DriverService;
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
@RequestMapping("/api/v1/drivers")
public class DriverController {

    private final DriverService service;

    public DriverController(DriverService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER')")
    public ResponseEntity<DriverResponse> createDriver(@Valid @RequestBody CreateDriverRequest request) {
        DriverResponse response = service.createDriver(request);
        return ResponseEntity.created(URI.create("/api/v1/drivers/" + response.id())).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<DriverResponse> listDrivers() {
        return service.listDrivers();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public DriverResponse getDriver(@PathVariable UUID id) {
        return service.getDriver(id);
    }

    @PostMapping("/{id}/licenses")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER')")
    public ResponseEntity<LicenseRecord> createLicenseRecord(@PathVariable UUID id,
                                                             @Valid @RequestBody CreateLicenseRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createLicenseRecord(id, request));
    }

    @PostMapping("/licenses/{licenseId}/verify")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','AUDITOR')")
    public LicenseRecord verifyLicense(@PathVariable UUID licenseId) {
        return service.verifyLicense(licenseId);
    }

    @PostMapping("/shifts")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public ResponseEntity<Shift> startShift(@Valid @RequestBody CreateShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.startShift(request));
    }

    @PostMapping("/shifts/{shiftId}/end")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public Shift endShift(@PathVariable UUID shiftId) {
        return service.endShift(shiftId);
    }

    @PostMapping("/assignments")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER')")
    public ResponseEntity<DriverAssignment> assign(@Valid @RequestBody AssignDriverRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.assign(request));
    }

    @GetMapping("/{id}/assignments")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public List<DriverAssignment> assignmentsForDriver(@PathVariable UUID id) {
        return service.assignmentsForDriver(id);
    }

    @GetMapping("/{id}/performance")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public DriverPerformanceResponse performance(@PathVariable UUID id) {
        return service.performance(id);
    }
}
