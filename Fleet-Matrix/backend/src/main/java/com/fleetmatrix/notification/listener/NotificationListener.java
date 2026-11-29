package com.fleetmatrix.notification.listener;

import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.event.DomainEvent;
import com.fleetmatrix.notification.domain.Notification;
import com.fleetmatrix.notification.dto.CreateNotificationRequest;
import com.fleetmatrix.notification.dto.NotificationResponse;
import com.fleetmatrix.notification.service.NotificationService;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {

    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationListener(NotificationService notificationService,
                                SimpMessagingTemplate messagingTemplate) {
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
    }

    @KafkaListener(topics = "#{@kafkaTopics.shipmentStatus}",
            groupId = "fleetmatrix-notification-shipment")
    public void onShipmentStatus(DomainEvent event) {
        if (event == null) {
            return;
        }
        UUID tenantId = event.getTenantId();
        try {
            TenantContext.set(tenantId);
            Map<String, Object> payload = payloadOf(event);
            Object statusValue = payload.get("status");
            String status = statusValue == null ? "UNKNOWN" : asString(statusValue);
            CreateNotificationRequest request = new CreateNotificationRequest(
                    null,
                    "IN_APP",
                    "Shipment status: " + status,
                    "Shipment " + event.getAggregateId() + " status changed to " + status,
                    event.getEventType(),
                    event.getAggregateId());
            Notification saved = notificationService.saveNotification(request);
            broadcast(tenantId, request, saved);
        } finally {
            TenantContext.clear();
        }
    }

    @KafkaListener(topics = "#{@kafkaTopics.trackingUpdated}",
            groupId = "fleetmatrix-notification-tracking")
    public void onTrackingUpdated(DomainEvent event) {
        if (event == null) {
            return;
        }
        UUID tenantId = event.getTenantId();
        try {
            TenantContext.set(tenantId);
            Map<String, Object> payload = payloadOf(event);
            Object source = payload.get("source");
            if (source == null || !"EXTERNAL".equals(asString(source).toUpperCase(Locale.ROOT))) {
                return;
            }
            UUID vehicleId = event.getAggregateId();
            CreateNotificationRequest request = new CreateNotificationRequest(
                    null,
                    "IN_APP",
                    "Tracking updated: " + vehicleId,
                    "External GPS update received for vehicle " + vehicleId,
                    event.getEventType(),
                    vehicleId);
            Notification saved = notificationService.saveNotification(request);
            broadcast(tenantId, request, saved);
        } finally {
            TenantContext.clear();
        }
    }

    @KafkaListener(topics = "#{@kafkaTopics.notification}",
            groupId = "fleetmatrix-notification-events")
    public void onNotification(DomainEvent event) {
        if (event == null) {
            return;
        }
        UUID tenantId = event.getTenantId();
        try {
            TenantContext.set(tenantId);
            Map<String, Object> payload = payloadOf(event);
            UUID aggregateId = event.getAggregateId();
            Object payloadAggregateId = payload.get("aggregateId");
            if (payloadAggregateId instanceof UUID uuid) {
                aggregateId = uuid;
            } else if (payloadAggregateId instanceof String text) {
                try {
                    aggregateId = UUID.fromString(text);
                } catch (IllegalArgumentException ignored) {
                    aggregateId = event.getAggregateId();
                }
            }
            CreateNotificationRequest request = new CreateNotificationRequest(
                    asString(payload.get("recipient")),
                    asString(payload.get("channel")),
                    asString(payload.get("title")),
                    asString(payload.get("message")),
                    asString(payload.get("eventType")),
                    aggregateId);
            Notification saved = notificationService.saveNotification(request);
            broadcast(tenantId, request, saved);
        } finally {
            TenantContext.clear();
        }
    }

    private Map<String, Object> payloadOf(DomainEvent event) {
        return event.getPayload() == null ? Map.of() : event.getPayload();
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private void broadcast(UUID tenantId, CreateNotificationRequest request, Notification saved) {
        NotificationResponse response = saved == null
                ? new NotificationResponse(null, request.recipient(), request.channel(), request.title(),
                        request.message(), "UNREAD", request.eventType(), request.aggregateId(), null, null)
                : toResponse(saved);
        String topic = "/topic/notifications." + (tenantId == null ? "system" : tenantId);
        messagingTemplate.convertAndSend(topic, response);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getRecipient(),
                notification.getChannel(), notification.getTitle(), notification.getMessage(),
                notification.getStatus(), notification.getEventType(), notification.getAggregateId(),
                notification.getReadAt(), notification.getCreatedAt());
    }
}
