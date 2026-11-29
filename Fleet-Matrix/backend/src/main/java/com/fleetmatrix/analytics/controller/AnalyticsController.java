package com.fleetmatrix.analytics.controller;

import com.fleetmatrix.analytics.dto.DashboardResponse;
import com.fleetmatrix.analytics.dto.DeliveryPerformanceResponse;
import com.fleetmatrix.analytics.dto.DriverPerformanceReportResponse;
import com.fleetmatrix.analytics.dto.FleetUtilizationResponse;
import com.fleetmatrix.analytics.dto.OperatingCostSummaryResponse;
import com.fleetmatrix.analytics.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/fleet-utilization")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','ANALYST','AUDITOR')")
    public FleetUtilizationResponse fleetUtilization() {
        return service.fleetUtilization();
    }

    @GetMapping("/delivery-performance")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public DeliveryPerformanceResponse deliveryPerformance() {
        return service.deliveryPerformance();
    }

    @GetMapping("/drivers")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','ANALYST','AUDITOR')")
    public DriverPerformanceReportResponse driverPerformance() {
        return service.driverPerformance();
    }

    @GetMapping("/costs")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public OperatingCostSummaryResponse operatingCosts() {
        return service.operatingCosts();
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','FINANCE_MANAGER','DISPATCHER','ANALYST','AUDITOR')")
    public DashboardResponse dashboard() {
        return service.dashboard();
    }
}
