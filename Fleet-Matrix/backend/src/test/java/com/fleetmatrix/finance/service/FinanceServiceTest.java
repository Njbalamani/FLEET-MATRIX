package com.fleetmatrix.finance.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.finance.domain.DeliveryCost;
import com.fleetmatrix.finance.domain.DeliveryCostRepository;
import com.fleetmatrix.finance.domain.FuelExpenseRepository;
import com.fleetmatrix.finance.domain.InvoiceRepository;
import com.fleetmatrix.finance.domain.TripExpenseRepository;
import com.fleetmatrix.finance.dto.CreateDeliveryCostRequest;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FinanceServiceTest {

    @Mock
    private FuelExpenseRepository fuelExpenseRepository;

    @Mock
    private TripExpenseRepository tripExpenseRepository;

    @Mock
    private DeliveryCostRepository deliveryCostRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private FinanceService service;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void recordDeliveryCostComputesTotalWhenMissing() {
        TenantContext.set(UUID.randomUUID());
        UUID shipmentId = UUID.randomUUID();
        CreateDeliveryCostRequest request = new CreateDeliveryCostRequest(shipmentId,
                new BigDecimal("120.00"), new BigDecimal("10.25"), new BigDecimal("2.50"),
                new BigDecimal("30.00"), null, "USD");
        when(deliveryCostRepository.save(any(DeliveryCost.class)))
                .thenAnswer(invocation -> (DeliveryCost) invocation.getArgument(0));

        DeliveryCost result = service.recordDeliveryCost(request);

        assertEquals(new BigDecimal("42.75"), result.getTotalCost());
        assertEquals(shipmentId, result.getShipmentId());
        verify(auditService).record(anyString(), anyString(), any(), anyMap());
    }

    @Test
    void recordDeliveryCostRecomputesZeroTotal() {
        TenantContext.set(UUID.randomUUID());
        CreateDeliveryCostRequest request = new CreateDeliveryCostRequest(UUID.randomUUID(),
                new BigDecimal("15.00"), new BigDecimal("10.00"), new BigDecimal("2.00"),
                new BigDecimal("3.00"), BigDecimal.ZERO, "USD");
        when(deliveryCostRepository.save(any(DeliveryCost.class)))
                .thenAnswer(invocation -> (DeliveryCost) invocation.getArgument(0));

        DeliveryCost result = service.recordDeliveryCost(request);

        assertEquals(new BigDecimal("15.00"), result.getTotalCost());
    }
}
