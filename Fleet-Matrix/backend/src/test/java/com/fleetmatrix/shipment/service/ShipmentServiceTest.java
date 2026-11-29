package com.fleetmatrix.shipment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.common.event.KafkaEventPublisher;
import com.fleetmatrix.common.event.KafkaTopics;
import com.fleetmatrix.shipment.domain.Shipment;
import com.fleetmatrix.shipment.domain.ShipmentEvent;
import com.fleetmatrix.shipment.domain.ShipmentEventRepository;
import com.fleetmatrix.shipment.domain.ShipmentRepository;
import com.fleetmatrix.shipment.domain.ShipmentStatus;
import com.fleetmatrix.shipment.domain.ShipmentStopRepository;
import com.fleetmatrix.shipment.dto.ShipmentResponse;
import com.fleetmatrix.shipment.dto.StatusUpdateRequest;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private ShipmentStopRepository shipmentStopRepository;

    @Mock
    private ShipmentEventRepository shipmentEventRepository;

    @Mock
    private KafkaEventPublisher kafkaEventPublisher;

    @Mock
    private KafkaTopics kafkaTopics;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private ShipmentService service;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateStatusPersistsEventAndPublishesKafkaMessage() {
        UUID tenantId = UUID.randomUUID();
        UUID shipmentId = UUID.randomUUID();
        TenantContext.set(tenantId);
        Shipment shipment = new Shipment();
        shipment.setId(shipmentId);
        shipment.setStatus(ShipmentStatus.PICKED_UP);
        StatusUpdateRequest request = new StatusUpdateRequest(
                "in_transit", "Hub 4", 12.3, 45.6, "Departed hub");
        when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(shipmentEventRepository.save(any(ShipmentEvent.class)))
                .thenAnswer(invocation -> (ShipmentEvent) invocation.getArgument(0));
        when(kafkaTopics.getShipmentStatus()).thenReturn("shipment-status");

        ShipmentResponse response = service.updateStatus(shipmentId, request);

        assertEquals(ShipmentStatus.IN_TRANSIT, response.status());
        assertEquals(ShipmentStatus.IN_TRANSIT, shipment.getStatus());
        ArgumentCaptor<ShipmentEvent> eventCaptor = ArgumentCaptor.forClass(ShipmentEvent.class);
        verify(shipmentEventRepository).save(eventCaptor.capture());
        ShipmentEvent event = eventCaptor.getValue();
        assertEquals(shipmentId, event.getShipmentId());
        assertEquals(ShipmentStatus.IN_TRANSIT, event.getStatus());
        assertEquals("Hub 4", event.getLocation());
        assertEquals("Departed hub", event.getNote());
        assertNotNull(event.getOccurredAt());

        ArgumentCaptor<Map<String, Object>> payloadCaptor = ArgumentCaptor.forClass(Map.class);
        verify(kafkaEventPublisher).publish(eq("shipment-status"), eq("SHIPMENT_STATUS_CHANGED"),
                eq(tenantId), eq(shipmentId), payloadCaptor.capture());
        Map<String, Object> payload = payloadCaptor.getValue();
        assertEquals(shipmentId, payload.get("shipmentId"));
        assertEquals(ShipmentStatus.IN_TRANSIT, payload.get("status"));
        assertEquals(ShipmentStatus.PICKED_UP, payload.get("previousStatus"));
        assertEquals("Hub 4", payload.get("location"));
        assertNotNull(payload.get("occurredAt"));
        verify(auditService).record(eq("SHIPMENT_STATUS_UPDATED"), eq("Shipment"), eq(shipmentId), anyMap());
    }
}
