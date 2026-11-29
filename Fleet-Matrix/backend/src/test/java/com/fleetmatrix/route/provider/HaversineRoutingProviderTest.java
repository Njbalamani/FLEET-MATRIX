package com.fleetmatrix.route.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class HaversineRoutingProviderTest {

    private final HaversineRoutingProvider provider = new HaversineRoutingProvider();

    @Test
    void distanceKmReturnsZeroForSamePoint() {
        assertEquals(0.0, provider.distanceKm(40.7128, -74.0060, 40.7128, -74.0060), 1e-9);
    }

    @Test
    void routeBuildsLegsWithCumulativeTotals() {
        RouteResult result = provider.route(List.of(
                new RoutePoint(40.7128, -74.0060, "NORMAL"),
                new RoutePoint(40.7200, -74.0100, "NORMAL"),
                new RoutePoint(40.7300, -74.0200, "NORMAL")));

        assertEquals(2, result.legs().size());
        assertTrue(result.totalDistanceKm() > 0.0);
        assertTrue(result.totalDurationMin() > 0.0);
        assertEquals(result.legs().get(0).distanceKm() + result.legs().get(1).distanceKm(),
                result.totalDistanceKm(), 1e-9);
        assertEquals(40.73, result.legs().get(1).latitude(), 1e-9);
    }

    @Test
    void routeReturnsEmptyResultForShortPointList() {
        RouteResult result = provider.route(List.of(new RoutePoint(40.7128, -74.0060, "NORMAL")));
        assertEquals(0.0, result.totalDistanceKm());
        assertTrue(result.legs().isEmpty());
    }
}
