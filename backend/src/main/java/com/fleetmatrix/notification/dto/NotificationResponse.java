package com.fleetmatrix.notification.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String recipient,
        String channel,
        String title,
        String message,
        String status,
        String eventType,
        UUID aggregateId,
        Instant readAt,
        Instant createdAt) {
}
