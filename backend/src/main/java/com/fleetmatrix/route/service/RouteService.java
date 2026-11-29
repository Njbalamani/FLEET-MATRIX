package com.fleetmatrix.route.service;

import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import com.fleetmatrix.route.domain.RoutePlan;
import com.fleetmatrix.route.domain.RoutePlanRepository;
import com.fleetmatrix.route.domain.RouteStop;
import com.fleetmatrix.route.domain.RouteStopRepository;
import com.fleetmatrix.route.dto.CreateRouteRequest;
import com.fleetmatrix.route.dto.EtaResponse;
import com.fleetmatrix.route.dto.RouteResponse;
import com.fleetmatrix.route.dto.RouteStopRequest;
import com.fleetmatrix.route.provider.RouteLeg;
import com.fleetmatrix.route.provider.RoutePoint;
import com.fleetmatrix.route.provider.RouteResult;
import com.fleetmatrix.route.provider.RoutingProvider;
import com.fleetmatrix.shipment.domain.ShipmentStop;
import com.fleetmatrix.shipment.domain.ShipmentStopRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
public class RouteService {

    private static final int HIGH_PRIORITY = 0;
    private static final int NORMAL_PRIORITY = 1;
    private static final int LOW_PRIORITY = 2;

    private final RoutePlanRepository routePlanRepository;
    private final RouteStopRepository routeStopRepository;
    private final ShipmentStopRepository shipmentStopRepository;
    private final RoutingProvider routingProvider;
    private final AuditService auditService;

    public RouteService(RoutePlanRepository routePlanRepository,
                        RouteStopRepository routeStopRepository,
                        ShipmentStopRepository shipmentStopRepository,
                        RoutingProvider routingProvider,
                        AuditService auditService) {
        this.routePlanRepository = routePlanRepository;
        this.routeStopRepository = routeStopRepository;
        this.shipmentStopRepository = shipmentStopRepository;
        this.routingProvider = routingProvider;
        this.auditService = auditService;
    }

    public RouteResponse createRoute(CreateRouteRequest request) {
        UUID tenantId = TenantContext.require();
        if (request == null) {
            throw new ApiException(400, "Route request is required");
        }
        validateCoordinates(request.originLat(), request.originLng(), "Origin");
        RoutePlan plan = new RoutePlan();
        plan.setTenantId(tenantId);
        plan.setRouteNumber(generateRouteNumber());
        plan.setOriginLat(request.originLat());
        plan.setOriginLng(request.originLng());
        plan.setStatus("PLANNED");
        plan.setOptimized(true);
        RoutePlan savedPlan = routePlanRepository.save(plan);

        List<RoutePoint> points = new ArrayList<>();
        points.add(new RoutePoint(request.originLat(), request.originLng(), "NORMAL"));
        List<RouteStop> stops = new ArrayList<>();
        int sequence = 1;
        if (request.stops() != null) {
            for (RouteStopRequest stopRequest : request.stops()) {
                if (stopRequest == null) {
                    throw new ApiException(400, "Route stop is required");
                }
                validateCoordinates(stopRequest.latitude(), stopRequest.longitude(), "Route stop");
                RouteStop stop = new RouteStop();
                stop.setRouteId(savedPlan.getId());
                stop.setSequence(sequence++);
                stop.setShipmentId(stopRequest.shipmentId());
                stop.setName(requireName(stopRequest.name()));
                stop.setLatitude(stopRequest.latitude());
                stop.setLongitude(stopRequest.longitude());
                stop.setPriority(normalizePriority(stopRequest.priority()));
                stops.add(stop);
                points.add(new RoutePoint(stopRequest.latitude(), stopRequest.longitude(), stop.getPriority()));
            }
        }
        List<RouteStop> savedStops = routeStopRepository.saveAll(stops);
        applyResult(savedPlan, savedStops, routingProvider.route(points));
        RoutePlan finalPlan = routePlanRepository.save(savedPlan);

        Map<String, Object> details = new HashMap<>();
        details.put("routeNumber", finalPlan.getRouteNumber());
        details.put("stopCount", savedStops.size());
        details.put("tenantId", tenantId);
        auditService.record("ROUTE_CREATED", "RoutePlan", finalPlan.getId(), details);
        return toResponse(finalPlan, savedStops);
    }

    @Transactional(readOnly = true)
    public RouteResponse getRoute(UUID id) {
        RoutePlan plan = requireRoute(id);
        return toResponse(plan, routeStopRepository.findByRouteIdOrderBySequenceAsc(plan.getId()));
    }

    public RouteResult optimize(List<RoutePoint> points) {
        return optimizeRoute(points);
    }

    public RouteResponse planFromShipments(List<UUID> shipmentIds) {
        UUID tenantId = TenantContext.require();
        if (shipmentIds == null || shipmentIds.isEmpty()) {
            throw new ApiException(400, "Shipment ids are required");
        }
        List<ShipmentStop> shipmentStops = new ArrayList<>();
        for (UUID shipmentId : shipmentIds) {
            if (shipmentId == null) {
                throw new ApiException(400, "Shipment id is required");
            }
            List<ShipmentStop> stops = shipmentStopRepository.findByShipmentIdOrderBySequenceAsc(shipmentId);
            if (stops != null) {
                shipmentStops.addAll(stops);
            }
        }
        shipmentStops.sort(Comparator
                .comparing(ShipmentStop::getPlannedArrival, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ShipmentStop::getSequence, Comparator.nullsLast(Comparator.naturalOrder())));
        if (shipmentStops.isEmpty()) {
            throw new ApiException(404, "No shipment stops found for route planning");
        }
        ShipmentStop first = shipmentStops.get(0);
        validateCoordinates(first.getLatitude(), first.getLongitude(), "Shipment stop");

        RoutePlan plan = new RoutePlan();
        plan.setTenantId(tenantId);
        plan.setRouteNumber(generateRouteNumber());
        plan.setOriginLat(first.getLatitude());
        plan.setOriginLng(first.getLongitude());
        plan.setStatus("PLANNED");
        plan.setOptimized(true);
        RoutePlan savedPlan = routePlanRepository.save(plan);

        List<RoutePoint> points = new ArrayList<>();
        points.add(new RoutePoint(first.getLatitude(), first.getLongitude(), "NORMAL"));
        List<RouteStop> stops = new ArrayList<>();
        int sequence = 1;
        for (ShipmentStop shipmentStop : shipmentStops) {
            validateCoordinates(shipmentStop.getLatitude(), shipmentStop.getLongitude(), "Shipment stop");
            RouteStop stop = new RouteStop();
            stop.setRouteId(savedPlan.getId());
            stop.setSequence(sequence++);
            stop.setShipmentId(shipmentStop.getShipmentId());
            stop.setName(requireName(shipmentStop.getLocationName()));
            stop.setLatitude(shipmentStop.getLatitude());
            stop.setLongitude(shipmentStop.getLongitude());
            stop.setPriority("NORMAL");
            stop.setEta(shipmentStop.getPlannedArrival());
            stops.add(stop);
            points.add(new RoutePoint(shipmentStop.getLatitude(), shipmentStop.getLongitude(), "NORMAL"));
        }
        List<RouteStop> savedStops = routeStopRepository.saveAll(stops);
        applyResult(savedPlan, savedStops, optimizeRoute(points));
        RoutePlan finalPlan = routePlanRepository.save(savedPlan);

        Map<String, Object> details = new HashMap<>();
        details.put("routeNumber", finalPlan.getRouteNumber());
        details.put("shipmentIds", shipmentIds);
        details.put("stopCount", savedStops.size());
        auditService.record("ROUTE_PLANNED_FROM_SHIPMENTS", "RoutePlan", finalPlan.getId(), details);
        return toResponse(finalPlan, savedStops);
    }

    public EtaResponse eta(UUID routeId, int stopSequence) {
        RoutePlan plan = requireRoute(routeId);
        List<RouteStop> stops = routeStopRepository.findByRouteIdOrderBySequenceAsc(plan.getId());
        RouteStop target = stops.stream()
                .filter(stop -> stop.getSequence() != null && stop.getSequence() == stopSequence)
                .findFirst()
                .orElseThrow(() -> new ApiException(404, "Route stop not found"));
        List<RoutePoint> points = points(plan, stops);
        RouteResult result = routingProvider.route(points);
        double cumulativeDistance = 0.0;
        double cumulativeDuration = 0.0;
        for (int i = 0; i < Math.min(stopSequence, result.legs().size()); i++) {
            RouteLeg leg = result.legs().get(i);
            cumulativeDistance += leg.distanceKm();
            cumulativeDuration += leg.durationMin();
        }
        Instant eta = Instant.now().plus(Duration.ofMillis((long) (cumulativeDuration * 60_000.0)));
        target.setEta(eta);
        routeStopRepository.save(target);
        Map<String, Object> details = new HashMap<>();
        details.put("stopSequence", stopSequence);
        details.put("eta", eta);
        details.put("cumulativeDistanceKm", cumulativeDistance);
        details.put("cumulativeDurationMin", cumulativeDuration);
        auditService.record("ROUTE_ETA_CALCULATED", "RouteStop", target.getId(), details);
        return new EtaResponse(plan.getId(), stopSequence, eta, cumulativeDistance, cumulativeDuration);
    }

    private RouteResult optimizeRoute(List<RoutePoint> points) {
        if (points == null || points.isEmpty()) {
            return routingProvider.route(points);
        }
        List<RoutePoint> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingInt(point -> priorityRank(point.priority())));
        return routingProvider.route(sorted);
    }

    private int priorityRank(String priority) {
        String value = priority == null ? "NORMAL" : priority.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "URGENT", "HIGH" -> HIGH_PRIORITY;
            case "LOW" -> LOW_PRIORITY;
            default -> NORMAL_PRIORITY;
        };
    }

    private void applyResult(RoutePlan plan, List<RouteStop> stops, RouteResult result) {
        plan.setTotalDistanceKm(round(result.totalDistanceKm()));
        plan.setTotalDurationMin(round(result.totalDurationMin()));
        plan.setOptimized(true);
        if (stops == null) {
            return;
        }
        Instant base = Instant.now();
        double cumulativeDuration = 0.0;
        for (int i = 0; i < stops.size(); i++) {
            RouteStop stop = stops.get(i);
            if (i < result.legs().size()) {
                RouteLeg leg = result.legs().get(i);
                stop.setDistanceFromPreviousKm(round(leg.distanceKm()));
                cumulativeDuration += leg.durationMin();
            }
            stop.setEta(base.plus(Duration.ofMillis((long) (cumulativeDuration * 60_000.0))));
        }
    }

    private List<RoutePoint> points(RoutePlan plan, List<RouteStop> stops) {
        List<RoutePoint> points = new ArrayList<>();
        points.add(new RoutePoint(plan.getOriginLat(), plan.getOriginLng(), "NORMAL"));
        for (RouteStop stop : stops) {
            points.add(new RoutePoint(stop.getLatitude(), stop.getLongitude(), stop.getPriority()));
        }
        return points;
    }

    private RoutePlan requireRoute(UUID id) {
        if (id == null) {
            throw new ApiException(400, "Route id is required");
        }
        return routePlanRepository.findById(id).orElseThrow(() -> new ApiException(404, "Route not found"));
    }

    private RouteResponse toResponse(RoutePlan plan, List<RouteStop> stops) {
        return new RouteResponse(plan.getId(), plan.getRouteNumber(), plan.getOriginLat(), plan.getOriginLng(),
                plan.getStatus(), plan.getTotalDistanceKm(), plan.getTotalDurationMin(), plan.isOptimized(), stops);
    }

    private String generateRouteNumber() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        String candidate = "RTE-" + suffix;
        return routePlanRepository.findByRouteNumberIgnoreCase(candidate).isPresent()
                ? "RTE-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT)
                : candidate;
    }

    private String normalizePriority(String priority) {
        return priority == null || priority.isBlank()
                ? "NORMAL" : priority.trim().toUpperCase(Locale.ROOT);
    }

    private String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new ApiException(400, "Route stop name is required");
        }
        return name.trim();
    }

    private void validateCoordinates(Double latitude, Double longitude, String label) {
        if (latitude == null || longitude == null || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new ApiException(400, label + " coordinates are invalid");
        }
    }

    private BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
