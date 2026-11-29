package com.fleetmatrix.route.provider;

import java.util.List;

public record RouteResult(double totalDistanceKm, double totalDurationMin, List<RouteLeg> legs) {
}
