package com.fleetmatrix.common.audit;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','AUDITOR')")
public class AuditLogController {

    private final AuditLogRepository repository;

    public AuditLogController(AuditLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Page<AuditLog> list(Pageable pageable) {
        return repository.findByOrderByOccurredAtDesc(pageable);
    }

    @GetMapping("/{id}")
    public AuditLog get(java.util.UUID id) {
        return repository.findById(id).orElseThrow(() -> new com.fleetmatrix.common.ApiException(404, "Audit log not found"));
    }
}
