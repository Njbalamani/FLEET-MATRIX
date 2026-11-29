package com.fleetmatrix.route.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.route.domain.RoutePlan;
import com.fleetmatrix.route.domain.RoutePlanRepository;
import com.fleetmatrix.route.domain.RouteStop;
import com.fleetmatrix.route.domain.RouteStopRepository;
import com.fleetmatrix.route.dto.CreateRouteRequest;
import com.fleetmatrix.route.dto.RouteResponse;
import com.fleetmatrix.route.dto.RouteStopRequest;
import com.fleetmatrix.route.provider.RouteLeg;
import com.fleetmatrix.route.provider.RoutePoint;
import com.fleetmatrix.route.provider.RouteResult;
import com.fleetmatrix.route.provider.RoutingProvider;
import com.fleetmatrix.shipment.domain.ShipmentStop;
import com.fleetmatrix.shipment.domain.ShipmentStopRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private RoutePlanRepository routePlanRepository;

    @Mock
    private RouteStopRepository routeStopRepository;

    @Mock
    private ShipmentStopRepository shipmentStopRepository;

    @Mock
    private RoutingProvider routingProvider;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private RouteService service;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void createRoutePersistsPlanStopsAndAudit() {
        UUID tenantId = UUID.randomUUID();
        UUID routeId = UUID.randomUUID();
        UUID shipmentId = UUID.randomUUID();
        TenantContext.set(tenantId);
        CreateRouteRequest request = new CreateRouteRequest(40.7128, -74.0060, List.of(
                new RouteStopRequest(shipmentId, "Stop A", 40.72, -74.01, "HIGH"),
                new RouteStopRequest(null, "Stop B", 40.73, -74.02, null)));
        when(routePlanRepository.save(any(RoutePlan.class))).thenAnswer(invocation -> {
            RoutePlan plan = invocation.getArgument(0);
            if (plan.getId() == null) {
                plan.setId(routeId);
            }
            return plan;
        });
        when(routeStopRepository.saveAll(ArgumentMatchers.<RouteStop>anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(routingProvider.route(anyList())).thenReturn(new RouteResult(5.0, 10.0, List.of(
                new RouteLeg(2.0, 4.0, 40.72, -74.01),
                new RouteLeg(3.0, 6.0, 40.73, -74.02))));

        RouteResponse response = service.createRoute(request);

        assertEquals(routeId, response.id());
        assertEquals(new BigDecimal("5.00"), response.totalDistanceKm());
        assertEquals(new BigDecimal("10.00"), response.totalDurationMin());
        assertEquals("PLANNED", response.status());
        ArgumentCaptor<List<RouteStop>> stopsCaptor = ArgumentCaptor.forClass(List.class);
        verify(routeStopRepository).saveAll(stopsCaptor.capture());
        List<RouteStop> stops = stopsCaptor.getValue();
        assertEquals(2, stops.size());
        assertEquals(1, stops.get(0).getSequence());
        assertEquals("HIGH", stops.get(0).getPriority());
        assertEquals(new BigDecimal("2.00"), stops.get(0).getDistanceFromPreviousKm());
        assertEquals("NORMAL", stops.get(1).getPriority());
        assertNotNull(stops.get(1).getEta());
        verify(auditService).record(eq("ROUTE_CREATED"), eq("RoutePlan"), eq(routeId), anyMap());
    }

    @Test
    @SuppressWarnings("unchecked")
    void planFromShipmentsSortsStopsByPlannedArrivalThenSequence() {
        UUID tenantId = UUID.randomUUID();
        UUID routeId = UUID.randomUUID();
        UUID shipmentId = UUID.randomUUID();
        TenantContext.set(tenantId);
        Instant now = Instant.now();
        ShipmentStop later = shipmentStop(shipmentId, 1, "Later", now.plus(1, ChronoUnit.HOURS));
        ShipmentStop withoutArrival = shipmentStop(shipmentId, 2, "No planned arrival", null);
        ShipmentStop earlier = shipmentStop(shipmentId, 3, "Earlier", now.minus(1, ChronoUnit.HOURS));
        when(shipmentStopRepository.findByShipmentIdOrderBySequenceAsc(shipmentId))
                .thenReturn(List.of(later, withoutArrival, earlier));
        when(routePlanRepository.save(any(RoutePlan.class))).thenAnswer(invocation -> {
            RoutePlan plan = invocation.getArgument(0);
            if (plan.getId() == null) {
                plan.setId(routeId);
            }
            return plan;
        });
        when(routeStopRepository.saveAll(ArgumentMatchers.<RouteStop>anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(routingProvider.route(anyList())).thenReturn(new RouteResult(12.0, 24.0, List.of(
                new RouteLeg(4.0, 8.0, 40.71, -74.0),
                new RouteLeg(4.0, 8.0, 40.72, -74.01),
                new RouteLeg(4.0, 12.0, 40.73, -74.02))));

        RouteResponse response = service.planFromShipments(List.of(shipmentId));

        assertEquals(routeId, response.id());
        assertEquals(new BigDecimal("12.00"), response.totalDistanceKm());
        assertEquals(new BigDecimal("24.00"), response.totalDurationMin());
        ArgumentCaptor<List<RouteStop>> stopsCaptor = ArgumentCaptor.forClass(List.class);
        verify(routeStopRepository).saveAll(stopsCaptor.capture());
        List<RouteStop> stops = stopsCaptor.getValue();
        assertEquals(List.of("Earlier", "Later", "No planned arrival"), stops.stream().map(RouteStop::getName).toList());
        assertEquals(1, stops.get(0).getSequence());
        assertEquals(shipmentId, stops.get(0).getShipmentId());
        ArgumentCaptor<List<RoutePoint>> pointsCaptor = ArgumentCaptor.forClass(List.class);
        verify(routingProvider).route(pointsCaptor.capture());
        assertEquals(4, pointsCaptor.getValue().size());
        verify(auditService).record(eq("ROUTE_PLANNED_FROM_SHIPMENTS"), eq("RoutePlan"), eq(routeId), anyMap());
    }

    private ShipmentStop shipmentStop(UUID shipmentId, int sequence, String name, Instant plannedArrival) {
        ShipmentStop stop = new ShipmentStop();
        stop.setShipmentId(shipmentId);
        stop.setSequence(sequence);
        stop.setLocationName(name);
        stop.setLatitude(40.7 + sequence / 100.0);
        stop.setLongitude(-74.0 - sequence / 100.0);
        stop.setPlannedArrival(plannedArrival);
        return stop;
    }
}
