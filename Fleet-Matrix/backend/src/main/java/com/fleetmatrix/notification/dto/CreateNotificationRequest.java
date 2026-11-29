package com.fleetmatrix.notification.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record CreateNotificationRequest(
        String recipient,
        String channel,
        @NotBlank String title,
        @NotBlank String message,
        String eventType,
        UUID aggregateId) {
}
