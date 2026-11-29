package com.fleetmatrix.analytics.service;

import com.fleetmatrix.analytics.dto.DashboardResponse;
import com.fleetmatrix.analytics.dto.DeliveryPerformanceResponse;
import com.fleetmatrix.analytics.dto.DriverPerformanceReportResponse;
import com.fleetmatrix.analytics.dto.FleetUtilizationResponse;
import com.fleetmatrix.analytics.dto.OperatingCostSummaryResponse;
import com.fleetmatrix.driver.domain.DriverAssignmentRepository;
import com.fleetmatrix.driver.domain.DriverRepository;
import com.fleetmatrix.driver.domain.ShiftRepository;
import com.fleetmatrix.finance.domain.DeliveryCost;
import com.fleetmatrix.finance.domain.DeliveryCostRepository;
import com.fleetmatrix.finance.domain.FuelExpense;
import com.fleetmatrix.finance.domain.FuelExpenseRepository;
import com.fleetmatrix.finance.domain.Invoice;
import com.fleetmatrix.finance.domain.InvoiceRepository;
import com.fleetmatrix.finance.domain.TripExpense;
import com.fleetmatrix.finance.domain.TripExpenseRepository;
import com.fleetmatrix.fleet.domain.VehicleRepository;
import com.fleetmatrix.notification.domain.NotificationRepository;
import com.fleetmatrix.shipment.domain.Shipment;
import com.fleetmatrix.shipment.domain.ShipmentRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL64;
    private static final long MILLIS_PER_HOUR = 3_600_000L;

    private final VehicleRepository vehicleRepository;
    private final ShipmentRepository shipmentRepository;
    private final DriverRepository driverRepository;
    private final DriverAssignmentRepository driverAssignmentRepository;
    private final ShiftRepository shiftRepository;
    private final FuelExpenseRepository fuelExpenseRepository;
    private final TripExpenseRepository tripExpenseRepository;
    private final DeliveryCostRepository deliveryCostRepository;
    private final InvoiceRepository invoiceRepository;
    private final NotificationRepository notificationRepository;

    public AnalyticsService(VehicleRepository vehicleRepository,
                            ShipmentRepository shipmentRepository,
                            DriverRepository driverRepository,
                            DriverAssignmentRepository driverAssignmentRepository,
                            ShiftRepository shiftRepository,
                            FuelExpenseRepository fuelExpenseRepository,
                            TripExpenseRepository tripExpenseRepository,
                            DeliveryCostRepository deliveryCostRepository,
                            InvoiceRepository invoiceRepository,
                            NotificationRepository notificationRepository) {
        this.vehicleRepository = vehicleRepository;
        this.shipmentRepository = shipmentRepository;
        this.driverRepository = driverRepository;
        this.driverAssignmentRepository = driverAssignmentRepository;
        this.shiftRepository = shiftRepository;
        this.fuelExpenseRepository = fuelExpenseRepository;
        this.tripExpenseRepository = tripExpenseRepository;
        this.deliveryCostRepository = deliveryCostRepository;
        this.invoiceRepository = invoiceRepository;
        this.notificationRepository = notificationRepository;
    }

    public FleetUtilizationResponse fleetUtilization() {
        long totalVehicles = vehicleRepository.count();
        long availableVehicles = vehicleRepository.countByStatus("AVAILABLE");
        long onTripVehicles = vehicleRepository.countByStatus("ON_TRIP");
        return new FleetUtilizationResponse(totalVehicles, availableVehicles, onTripVehicles,
                percentage(onTripVehicles, totalVehicles));
    }

    public DeliveryPerformanceResponse deliveryPerformance() {
        List<Shipment> shipments = shipmentRepository.findAll();
        long totalShipments = shipmentRepository.count();
        long delivered = shipmentRepository.countByStatus("DELIVERED");
        List<DeliveryCost> costs = deliveryCostRepository.findAll();
        return new DeliveryPerformanceResponse(totalShipments, delivered,
                percentage(delivered, totalShipments), averageDeliveryHours(shipments),
                average(costs.stream().map(DeliveryCost::getTotalCost).toList()));
    }

    public DriverPerformanceReportResponse driverPerformance() {
        long assignmentsCompleted = driverAssignmentRepository.findAll().stream()
                .filter(assignment -> "COMPLETED".equalsIgnoreCase(assignment.getStatus())
                        || assignment.getReleasedAt() != null)
                .count();
        List<BigDecimal> shiftHours = shiftRepository.findAll().stream()
                .map(shift -> shift.getActualHours() != null ? shift.getActualHours() : shift.getPlannedHours())
                .toList();
        return new DriverPerformanceReportResponse(driverRepository.count(),
                driverRepository.countByStatus("ACTIVE"), assignmentsCompleted, average(shiftHours));
    }

    public OperatingCostSummaryResponse operatingCosts() {
        List<FuelExpense> fuelExpenses = fuelExpenseRepository.findAll();
        List<TripExpense> tripExpenses = tripExpenseRepository.findAll();
        List<DeliveryCost> deliveryCosts = deliveryCostRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        String currency = firstCurrency(Stream.of(
                        fuelExpenses.stream().map(FuelExpense::getCurrency),
                        tripExpenses.stream().map(TripExpense::getCurrency),
                        deliveryCosts.stream().map(DeliveryCost::getCurrency),
                        invoices.stream().map(Invoice::getCurrency))
                .flatMap(values -> values));
        return new OperatingCostSummaryResponse(
                sum(fuelExpenses.stream().map(FuelExpense::getAmount)),
                sum(tripExpenses.stream().map(TripExpense::getAmount)),
                sum(deliveryCosts.stream().map(DeliveryCost::getTotalCost)),
                sum(invoices.stream().map(Invoice::getAmount)),
                currency);
    }

    public DashboardResponse dashboard() {
        return new DashboardResponse(fleetUtilization(), deliveryPerformance(), driverPerformance(),
                operatingCosts(), notificationRepository.countByStatus("UNREAD"));
    }

    private BigDecimal percentage(long part, long total) {
        if (total <= 0) {
            return zero();
        }
        return BigDecimal.valueOf(part)
                .multiply(BigDecimal.valueOf(100), MATH_CONTEXT)
                .divide(BigDecimal.valueOf(total), MATH_CONTEXT)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal averageDeliveryHours(List<Shipment> shipments) {
        List<BigDecimal> durations = shipments.stream()
                .filter(shipment -> shipment.getPickupTime() != null && shipment.getDeliveredAt() != null
                        && !shipment.getDeliveredAt().isBefore(shipment.getPickupTime()))
                .map(shipment -> BigDecimal.valueOf(
                                Duration.between(shipment.getPickupTime(), shipment.getDeliveredAt()).toMillis())
                        .divide(BigDecimal.valueOf(MILLIS_PER_HOUR), MATH_CONTEXT))
                .toList();
        return average(durations);
    }

    private BigDecimal average(List<BigDecimal> values) {
        List<BigDecimal> present = values.stream().filter(Objects::nonNull).toList();
        if (present.isEmpty()) {
            return zero();
        }
        BigDecimal total = present.stream().reduce(BigDecimal.ZERO,
                (left, right) -> left.add(right, MATH_CONTEXT));
        return total.divide(BigDecimal.valueOf(present.size()), MATH_CONTEXT)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sum(Stream<BigDecimal> values) {
        return values.filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, (left, right) -> left.add(right, MATH_CONTEXT))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private String firstCurrency(Stream<String> currencies) {
        return currencies.filter(currency -> currency != null && !currency.isBlank())
                .findFirst()
                .map(currency -> currency.trim().toUpperCase(Locale.ROOT))
                .orElse("USD");
    }
}
