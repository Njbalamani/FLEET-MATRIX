package com.fleetmatrix.common.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventPublisher {

    private final KafkaTemplate<String, DomainEvent> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, DomainEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(String topic, String eventType, UUID tenantId, UUID aggregateId, Map<String, Object> payload) {
        DomainEvent event = DomainEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(eventType)
                .tenantId(tenantId)
                .aggregateId(aggregateId)
                .payload(payload)
                .occurredAt(Instant.now())
                .build();
        kafkaTemplate.send(topic, tenantId == null ? "system" : tenantId.toString(), event);
    }
}
