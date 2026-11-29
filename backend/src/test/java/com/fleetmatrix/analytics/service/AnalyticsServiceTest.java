package com.fleetmatrix.analytics.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.fleetmatrix.analytics.dto.DeliveryPerformanceResponse;
import com.fleetmatrix.driver.domain.DriverAssignmentRepository;
import com.fleetmatrix.driver.domain.DriverRepository;
import com.fleetmatrix.driver.domain.ShiftRepository;
import com.fleetmatrix.finance.domain.DeliveryCostRepository;
import com.fleetmatrix.finance.domain.FuelExpenseRepository;
import com.fleetmatrix.finance.domain.InvoiceRepository;
import com.fleetmatrix.finance.domain.TripExpenseRepository;
import com.fleetmatrix.fleet.domain.VehicleRepository;
import com.fleetmatrix.notification.domain.NotificationRepository;
import com.fleetmatrix.shipment.domain.ShipmentRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private DriverAssignmentRepository driverAssignmentRepository;

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private FuelExpenseRepository fuelExpenseRepository;

    @Mock
    private TripExpenseRepository tripExpenseRepository;

    @Mock
    private DeliveryCostRepository deliveryCostRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private AnalyticsService service;

    @Test
    void deliveryPerformanceCalculatesSuccessRate() {
        when(shipmentRepository.findAll()).thenReturn(List.of());
        when(shipmentRepository.count()).thenReturn(10L);
        when(shipmentRepository.countByStatus("DELIVERED")).thenReturn(7L);
        when(deliveryCostRepository.findAll()).thenReturn(List.of());

        DeliveryPerformanceResponse response = service.deliveryPerformance();

        assertEquals(10L, response.totalShipments());
        assertEquals(7L, response.delivered());
        assertEquals(new BigDecimal("70.00"), response.successRatePercent());
    }
}
