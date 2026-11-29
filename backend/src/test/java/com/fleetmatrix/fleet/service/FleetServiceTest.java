package com.fleetmatrix.fleet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.fleet.domain.MaintenanceRecordRepository;
import com.fleetmatrix.fleet.domain.Vehicle;
import com.fleetmatrix.fleet.domain.VehicleDocumentRepository;
import com.fleetmatrix.fleet.domain.VehicleRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FleetServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private MaintenanceRecordRepository maintenanceRepository;

    @Mock
    private VehicleDocumentRepository documentRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private FleetService service;

    @Test
    void setAvailabilityRejectsInvalidStatus() {
        UUID vehicleId = UUID.randomUUID();

        ApiException exception = assertThrows(ApiException.class,
                () -> service.setAvailability(vehicleId, "FLYING"));

        assertEquals(400, exception.getStatus());
        verify(vehicleRepository, never()).findById(any());
        verify(vehicleRepository, never()).save(any());
        verify(auditService, never()).record(anyString(), anyString(), any(), anyMap());
    }

    @Test
    void setAvailabilityUpdatesValidStatus() {
        UUID vehicleId = UUID.randomUUID();
        Vehicle vehicle = new Vehicle();
        vehicle.setId(vehicleId);
        vehicle.setStatus("AVAILABLE");
        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        assertEquals("ON_TRIP", service.setAvailability(vehicleId, "on_trip").status());
        verify(auditService).record(anyString(), anyString(), any(), anyMap());
    }
}
