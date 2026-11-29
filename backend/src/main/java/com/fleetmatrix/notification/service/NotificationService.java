package com.fleetmatrix.notification.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import com.fleetmatrix.notification.domain.Notification;
import com.fleetmatrix.notification.domain.NotificationRepository;
import com.fleetmatrix.notification.dto.CreateNotificationRequest;
import com.fleetmatrix.notification.dto.NotificationResponse;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final KafkaTopics kafkaTopics;
    private final AuditService auditService;

    public NotificationService(NotificationRepository notificationRepository,
                               KafkaEventPublisher kafkaEventPublisher,
                               KafkaTopics kafkaTopics,
                               AuditService auditService) {
        this.notificationRepository = notificationRepository;
        this.kafkaEventPublisher = kafkaEventPublisher;
        this.kafkaTopics = kafkaTopics;
        this.auditService = auditService;
    }

    public NotificationResponse create(CreateNotificationRequest request) {
        Notification saved = persist(request);
        publish(saved);
        auditService.record("NOTIFICATION_CREATED", "Notification", saved.getId(), details(saved));
        return toResponse(saved);
    }

    public Notification saveNotification(CreateNotificationRequest request) {
        Notification saved = persist(request);
        auditService.record("NOTIFICATION_RECEIVED", "Notification", saved.getId(), details(saved));
        return saved;
    }

    public NotificationResponse markRead(UUID id) {
        if (id == null) {
            throw new ApiException(400, "Notification id is required");
        }
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Notification not found"));
        notification.setStatus("READ");
        notification.setReadAt(Instant.now());
        Notification saved = notificationRepository.save(notification);
        Map<String, Object> details = new HashMap<>();
        details.put("notificationId", saved.getId());
        details.put("readAt", saved.getReadAt());
        auditService.record("NOTIFICATION_MARKED_READ", "Notification", saved.getId(), details);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list() {
        return notificationRepository.findAll().stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt,
                        Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByStatus("UNREAD");
    }

    private Notification persist(CreateNotificationRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()
                || request.message() == null || request.message().isBlank()) {
            throw new ApiException(400, "Notification title and message are required");
        }
        Notification notification = new Notification();
        notification.setRecipient(request.recipient());
        notification.setChannel(normalizeChannel(request.channel()));
        notification.setTitle(request.title().trim());
        notification.setMessage(request.message().trim());
        notification.setStatus("UNREAD");
        notification.setEventType(request.eventType());
        notification.setAggregateId(request.aggregateId());
        return notificationRepository.save(notification);
    }

    private void publish(Notification notification) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("notificationId", notification.getId());
        payload.put("recipient", notification.getRecipient());
        payload.put("channel", notification.getChannel());
        payload.put("title", notification.getTitle());
        payload.put("message", notification.getMessage());
        payload.put("status", notification.getStatus());
        payload.put("eventType", notification.getEventType());
        payload.put("aggregateId", notification.getAggregateId());
        kafkaEventPublisher.publish(kafkaTopics.getNotification(), "NOTIFICATION_CREATED",
                TenantContext.get().orElse(null), notification.getId(), payload);
    }

    private Map<String, Object> details(Notification notification) {
        Map<String, Object> details = new HashMap<>();
        details.put("notificationId", notification.getId());
        details.put("title", notification.getTitle());
        details.put("status", notification.getStatus());
        details.put("eventType", notification.getEventType());
        return details;
    }

    private String normalizeChannel(String channel) {
        return channel == null || channel.isBlank()
                ? "IN_APP"
                : channel.trim().toUpperCase(Locale.ROOT);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getRecipient(),
                notification.getChannel(), notification.getTitle(), notification.getMessage(),
                notification.getStatus(), notification.getEventType(), notification.getAggregateId(),
                notification.getReadAt(), notification.getCreatedAt());
    }
}
