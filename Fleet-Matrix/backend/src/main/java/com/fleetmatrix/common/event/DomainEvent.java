package com.fleetmatrix.common.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DomainEvent {
    private UUID eventId;
    private String eventType;
    private UUID tenantId;
    private UUID aggregateId;
    private Map<String, Object> payload;
    private Instant occurredAt;
}
