package com.fleetmatrix.driver.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleetmatrix.auth.security.AuthenticatedPrincipal;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.driver.domain.DriverAssignmentRepository;
import com.fleetmatrix.driver.domain.DriverRepository;
import com.fleetmatrix.driver.domain.LicenseRecord;
import com.fleetmatrix.driver.domain.LicenseRecordRepository;
import com.fleetmatrix.driver.domain.ShiftRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private LicenseRecordRepository licenseRecordRepository;

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private DriverAssignmentRepository assignmentRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private DriverService service;

    @BeforeEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearAuthenticationAfterTest() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void verifyLicenseMarksRecordVerifiedAndAudits() {
        UUID licenseId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        LicenseRecord record = new LicenseRecord();
        record.setId(licenseId);
        record.setDriverId(driverId);
        record.setLicenseNumber("DL-1234");
        record.setVerified(false);
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal(UUID.randomUUID(), "verifier@fleetmatrix.test", List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        when(licenseRecordRepository.findById(licenseId)).thenReturn(Optional.of(record));
        when(licenseRecordRepository.save(record)).thenReturn(record);

        LicenseRecord result = service.verifyLicense(licenseId);

        assertTrue(result.isVerified());
        assertNotNull(result.getVerifiedAt());
        assertEquals("verifier@fleetmatrix.test", result.getVerifiedBy());
        verify(licenseRecordRepository).save(record);
        verify(auditService).record(eq("LICENSE_VERIFIED"), eq("LicenseRecord"), eq(licenseId), anyMap());
    }

    @Test
    void verifyLicenseRejectsMissingRecord() {
        UUID licenseId = UUID.randomUUID();
        when(licenseRecordRepository.findById(licenseId)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () -> service.verifyLicense(licenseId));

        assertEquals(404, exception.getStatus());
        verify(licenseRecordRepository, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), anyMap());
    }
}
