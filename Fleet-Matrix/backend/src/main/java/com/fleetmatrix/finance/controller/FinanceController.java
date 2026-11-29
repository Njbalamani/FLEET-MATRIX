package com.fleetmatrix.finance.controller;

import com.fleetmatrix.finance.domain.DeliveryCost;
import com.fleetmatrix.finance.domain.FuelExpense;
import com.fleetmatrix.finance.domain.TripExpense;
import com.fleetmatrix.finance.dto.CreateDeliveryCostRequest;
import com.fleetmatrix.finance.dto.CreateFuelExpenseRequest;
import com.fleetmatrix.finance.dto.CreateInvoiceRequest;
import com.fleetmatrix.finance.dto.CreateTripExpenseRequest;
import com.fleetmatrix.finance.dto.FinanceSummaryResponse;
import com.fleetmatrix.finance.dto.InvoiceResponse;
import com.fleetmatrix.finance.service.FinanceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/finance")
public class FinanceController {

    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    @PostMapping("/fuel")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','FLEET_MANAGER')")
    public FuelExpense addFuelExpense(@Valid @RequestBody CreateFuelExpenseRequest request) {
        return service.addFuelExpense(request);
    }

    @PostMapping("/trip-expenses")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','FLEET_MANAGER')")
    public TripExpense addTripExpense(@Valid @RequestBody CreateTripExpenseRequest request) {
        return service.addTripExpense(request);
    }

    @PostMapping("/delivery-costs")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','FLEET_MANAGER')")
    public DeliveryCost recordDeliveryCost(@Valid @RequestBody CreateDeliveryCostRequest request) {
        return service.recordDeliveryCost(request);
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER')")
    public InvoiceResponse createInvoice(@Valid @RequestBody CreateInvoiceRequest request) {
        return service.createInvoice(request);
    }

    @PostMapping("/invoices/{id}/pay")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER')")
    public InvoiceResponse markInvoicePaid(@PathVariable UUID id) {
        return service.markInvoicePaid(id);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public FinanceSummaryResponse summary() {
        return service.summary();
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public List<InvoiceResponse> listInvoices() {
        return service.listInvoices();
    }
}
