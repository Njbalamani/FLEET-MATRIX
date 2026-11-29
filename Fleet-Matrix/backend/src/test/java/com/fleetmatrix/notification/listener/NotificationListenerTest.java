package com.fleetmatrix.notification.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.event.DomainEvent;
import com.fleetmatrix.notification.domain.Notification;
import com.fleetmatrix.notification.dto.CreateNotificationRequest;
import com.fleetmatrix.notification.dto.NotificationResponse;
import com.fleetmatrix.notification.service.NotificationService;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class NotificationListenerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private NotificationListener listener;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void shipmentStatusCreatesNotificationAndBroadcasts() {
        UUID tenantId = UUID.randomUUID();
        UUID shipmentId = UUID.randomUUID();
        DomainEvent event = DomainEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType("SHIPMENT_STATUS_CHANGED")
                .tenantId(tenantId)
                .aggregateId(shipmentId)
                .payload(Map.of("status", "IN_TRANSIT"))
                .occurredAt(Instant.now())
                .build();
        Notification saved = new Notification();
        saved.setId(UUID.randomUUID());
        saved.setTitle("Shipment status: IN_TRANSIT");
        when(notificationService.saveNotification(any(CreateNotificationRequest.class))).thenReturn(saved);

        listener.onShipmentStatus(event);

        ArgumentCaptor<CreateNotificationRequest> requestCaptor =
                ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService).saveNotification(requestCaptor.capture());
        CreateNotificationRequest request = requestCaptor.getValue();
        assertEquals("Shipment status: IN_TRANSIT", request.title());
        assertEquals(shipmentId, request.aggregateId());
        verify(messagingTemplate).convertAndSend(eq("/topic/notifications." + tenantId),
                any(NotificationResponse.class));
        assertTrue(TenantContext.get().isEmpty());
    }

    @Test
    void simulatedTrackingDoesNotCreateNotification() {
        UUID tenantId = UUID.randomUUID();
        DomainEvent event = DomainEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType("TRACKING_UPDATED")
                .tenantId(tenantId)
                .aggregateId(UUID.randomUUID())
                .payload(Map.of("source", "SIMULATED"))
                .occurredAt(Instant.now())
                .build();

        listener.onTrackingUpdated(event);

        verifyNoInteractions(notificationService, messagingTemplate);
        assertTrue(TenantContext.get().isEmpty());
    }
}
