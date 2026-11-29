package com.fleetmatrix.finance.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.finance.domain.DeliveryCost;
import com.fleetmatrix.finance.domain.DeliveryCostRepository;
import com.fleetmatrix.finance.domain.FuelExpense;
import com.fleetmatrix.finance.domain.FuelExpenseRepository;
import com.fleetmatrix.finance.domain.Invoice;
import com.fleetmatrix.finance.domain.InvoiceRepository;
import com.fleetmatrix.finance.domain.TripExpense;
import com.fleetmatrix.finance.domain.TripExpenseRepository;
import com.fleetmatrix.finance.dto.CreateDeliveryCostRequest;
import com.fleetmatrix.finance.dto.CreateFuelExpenseRequest;
import com.fleetmatrix.finance.dto.CreateInvoiceRequest;
import com.fleetmatrix.finance.dto.CreateTripExpenseRequest;
import com.fleetmatrix.finance.dto.FinanceSummaryResponse;
import com.fleetmatrix.finance.dto.InvoiceResponse;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceService {

    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL64;

    private final FuelExpenseRepository fuelExpenseRepository;
    private final TripExpenseRepository tripExpenseRepository;
    private final DeliveryCostRepository deliveryCostRepository;
    private final InvoiceRepository invoiceRepository;
    private final AuditService auditService;

    public FinanceService(FuelExpenseRepository fuelExpenseRepository,
                          TripExpenseRepository tripExpenseRepository,
                          DeliveryCostRepository deliveryCostRepository,
                          InvoiceRepository invoiceRepository,
                          AuditService auditService) {
        this.fuelExpenseRepository = fuelExpenseRepository;
        this.tripExpenseRepository = tripExpenseRepository;
        this.deliveryCostRepository = deliveryCostRepository;
        this.invoiceRepository = invoiceRepository;
        this.auditService = auditService;
    }

    public FuelExpense addFuelExpense(CreateFuelExpenseRequest request) {
        if (request == null || request.amount() == null || request.expenseDate() == null) {
            throw new ApiException(400, "Amount and expense date are required");
        }
        FuelExpense expense = new FuelExpense();
        expense.setVehicleId(request.vehicleId());
        expense.setDriverId(request.driverId());
        expense.setShipmentId(request.shipmentId());
        expense.setLiters(request.liters());
        expense.setAmount(money(request.amount()));
        expense.setCurrency(normalizeCurrency(request.currency()));
        expense.setStation(request.station());
        expense.setExpenseDate(request.expenseDate());
        FuelExpense saved = fuelExpenseRepository.save(expense);
        Map<String, Object> details = new HashMap<>();
        details.put("amount", saved.getAmount());
        details.put("currency", saved.getCurrency());
        details.put("expenseDate", saved.getExpenseDate());
        auditService.record("FUEL_EXPENSE_RECORDED", "FuelExpense", saved.getId(), details);
        return saved;
    }

    public TripExpense addTripExpense(CreateTripExpenseRequest request) {
        if (request == null || request.category() == null || request.category().isBlank()
                || request.amount() == null || request.expenseDate() == null) {
            throw new ApiException(400, "Category, amount and expense date are required");
        }
        TripExpense expense = new TripExpense();
        expense.setShipmentId(request.shipmentId());
        expense.setCategory(request.category().trim());
        expense.setAmount(money(request.amount()));
        expense.setCurrency(normalizeCurrency(request.currency()));
        expense.setDescription(request.description());
        expense.setExpenseDate(request.expenseDate());
        TripExpense saved = tripExpenseRepository.save(expense);
        Map<String, Object> details = new HashMap<>();
        details.put("category", saved.getCategory());
        details.put("amount", saved.getAmount());
        details.put("currency", saved.getCurrency());
        auditService.record("TRIP_EXPENSE_RECORDED", "TripExpense", saved.getId(), details);
        return saved;
    }

    public DeliveryCost recordDeliveryCost(CreateDeliveryCostRequest request) {
        if (request == null || request.shipmentId() == null) {
            throw new ApiException(400, "Shipment id is required");
        }
        BigDecimal fuelCost = money(request.fuelCost());
        BigDecimal tollCost = money(request.tollCost());
        BigDecimal laborCost = money(request.laborCost());
        BigDecimal suppliedTotal = request.totalCost() == null ? null : money(request.totalCost());
        BigDecimal totalCost = suppliedTotal != null && suppliedTotal.compareTo(BigDecimal.ZERO) != 0
                ? suppliedTotal
                : fuelCost.add(tollCost, MATH_CONTEXT)
                        .add(laborCost, MATH_CONTEXT)
                        .setScale(2, RoundingMode.HALF_UP);
        DeliveryCost cost = new DeliveryCost();
        cost.setShipmentId(request.shipmentId());
        cost.setDistanceKm(request.distanceKm());
        cost.setFuelCost(fuelCost);
        cost.setTollCost(tollCost);
        cost.setLaborCost(laborCost);
        cost.setTotalCost(totalCost);
        cost.setCurrency(normalizeCurrency(request.currency()));
        DeliveryCost saved = deliveryCostRepository.save(cost);
        Map<String, Object> details = new HashMap<>();
        details.put("shipmentId", saved.getShipmentId());
        details.put("totalCost", saved.getTotalCost());
        details.put("currency", saved.getCurrency());
        auditService.record("DELIVERY_COST_RECORDED", "DeliveryCost", saved.getId(), details);
        return saved;
    }

    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        if (request == null || request.customer() == null || request.customer().isBlank()
                || request.amount() == null) {
            throw new ApiException(400, "Customer and amount are required");
        }
        String invoiceNumber = request.invoiceNumber() == null || request.invoiceNumber().isBlank()
                ? generateInvoiceNumber()
                : request.invoiceNumber().trim().toUpperCase(Locale.ROOT);
        if (invoiceRepository.findByInvoiceNumberIgnoreCase(invoiceNumber).isPresent()) {
            throw new ApiException(409, "Invoice number is already in use");
        }
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setCustomer(request.customer().trim());
        invoice.setShipmentId(request.shipmentId());
        invoice.setAmount(money(request.amount()));
        invoice.setCurrency(normalizeCurrency(request.currency()));
        invoice.setStatus("DRAFT");
        invoice.setIssuedAt(request.issuedAt() == null ? Instant.now() : request.issuedAt());
        invoice.setDueAt(request.dueAt());
        Invoice saved = invoiceRepository.save(invoice);
        Map<String, Object> details = new HashMap<>();
        details.put("invoiceNumber", saved.getInvoiceNumber());
        details.put("amount", saved.getAmount());
        details.put("status", saved.getStatus());
        auditService.record("INVOICE_CREATED", "Invoice", saved.getId(), details);
        return toResponse(saved);
    }

    public InvoiceResponse markInvoicePaid(UUID id) {
        if (id == null) {
            throw new ApiException(400, "Invoice id is required");
        }
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Invoice not found"));
        invoice.setStatus("PAID");
        invoice.setPaidAt(Instant.now());
        Invoice saved = invoiceRepository.save(invoice);
        Map<String, Object> details = new HashMap<>();
        details.put("invoiceNumber", saved.getInvoiceNumber());
        details.put("paidAt", saved.getPaidAt());
        auditService.record("INVOICE_MARKED_PAID", "Invoice", saved.getId(), details);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices() {
        return invoiceRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FinanceSummaryResponse summary() {
        List<FuelExpense> fuelExpenses = fuelExpenseRepository.findAll();
        List<TripExpense> tripExpenses = tripExpenseRepository.findAll();
        List<DeliveryCost> deliveryCosts = deliveryCostRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        BigDecimal paidTotal = total(invoices.stream()
                .filter(invoice -> "PAID".equalsIgnoreCase(invoice.getStatus()))
                .map(Invoice::getAmount));
        return new FinanceSummaryResponse(
                total(fuelExpenses.stream().map(FuelExpense::getAmount)),
                total(tripExpenses.stream().map(TripExpense::getAmount)),
                total(deliveryCosts.stream().map(DeliveryCost::getTotalCost)),
                total(invoices.stream().map(Invoice::getAmount)),
                paidTotal,
                "USD");
    }

    private BigDecimal total(Stream<BigDecimal> values) {
        return values.filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, (left, right) -> left.add(right, MATH_CONTEXT))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeCurrency(String currency) {
        return currency == null || currency.isBlank()
                ? "USD"
                : currency.trim().toUpperCase(Locale.ROOT);
    }

    private String generateInvoiceNumber() {
        String shortUuid = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return "INV-" + shortUuid.toUpperCase(Locale.ROOT);
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getInvoiceNumber(), invoice.getCustomer(),
                invoice.getShipmentId(), invoice.getAmount(), invoice.getCurrency(), invoice.getStatus(),
                invoice.getIssuedAt(), invoice.getDueAt(), invoice.getPaidAt());
    }
}
