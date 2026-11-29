package com.fleetmatrix.notification.controller;

import com.fleetmatrix.notification.dto.CreateNotificationRequest;
import com.fleetmatrix.notification.dto.NotificationResponse;
import com.fleetmatrix.notification.service.NotificationService;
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
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','WAREHOUSE_MANAGER','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public List<NotificationResponse> list() {
        return service.list();
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','WAREHOUSE_MANAGER','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public long unreadCount() {
        return service.unreadCount();
    }

    @PostMapping({"", "/"})
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','FINANCE_MANAGER')")
    public NotificationResponse create(@Valid @RequestBody CreateNotificationRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','FLEET_MANAGER','DISPATCHER','DRIVER','WAREHOUSE_MANAGER','FINANCE_MANAGER','ANALYST','AUDITOR')")
    public NotificationResponse markRead(@PathVariable UUID id) {
        return service.markRead(id);
    }
}
