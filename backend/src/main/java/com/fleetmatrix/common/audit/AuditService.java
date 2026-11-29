package com.fleetmatrix.common.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleetmatrix.auth.security.AuthenticatedPrincipal;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final KafkaEventPublisher publisher;
    private final KafkaTopics topics;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repository, KafkaEventPublisher publisher,
                        KafkaTopics topics, ObjectMapper objectMapper) {
        this.repository = repository;
        this.publisher = publisher;
        this.topics = topics;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String action, String entityType, UUID entityId, Map<String, Object> details) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setActor(currentActor());
        log.setDetails(toJson(details));
        log.setOccurredAt(Instant.now());
        repository.save(log);
        publisher.publish(topics.getAudit(), action, TenantContext.get().orElse(null), entityId, details);
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return "system";
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedPrincipal authenticated) {
            return authenticated.email();
        }
        return authentication.getName();
    }

    private String toJson(Map<String, Object> details) {
        if (details == null || details.isEmpty()) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException ex) {
            return "{\"error\":\"details could not be serialized\"}";
        }
    }
}
