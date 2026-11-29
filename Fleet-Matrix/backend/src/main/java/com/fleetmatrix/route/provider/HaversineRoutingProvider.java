package com.fleetmatrix.route.provider;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fleetmatrix.routing.provider", havingValue = "HAVERSINE")
public class HaversineRoutingProvider implements RoutingProvider {

    private static final double EARTH_RADIUS_KM = 6371.0088;
    private static final double URBAN_SPEED_KPH = 40.0;

    @Override
    public RouteResult route(List<RoutePoint> points) {
        if (points == null || points.size() < 2) {
            return new RouteResult(0.0, 0.0, List.of());
        }
        List<RouteLeg> legs = new ArrayList<>();
        RoutePoint previous = points.get(0);
        double totalDistance = 0.0;
        double totalDuration = 0.0;
        for (int i = 1; i < points.size(); i++) {
            RoutePoint current = points.get(i);
            double distanceKm = distanceKm(previous.latitude(), previous.longitude(),
                    current.latitude(), current.longitude());
            double durationMin = distanceKm / URBAN_SPEED_KPH * 60.0;
            legs.add(new RouteLeg(distanceKm, durationMin, current.latitude(), current.longitude()));
            totalDistance += distanceKm;
            totalDuration += durationMin;
            previous = current;
        }
        return new RouteResult(totalDistance, totalDuration, legs);
    }

    public double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);
        double deltaLat = lat2 - lat1;
        double deltaLng = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(deltaLat / 2.0) * Math.sin(deltaLat / 2.0)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(deltaLng / 2.0) * Math.sin(deltaLng / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return EARTH_RADIUS_KM * c;
    }
}
