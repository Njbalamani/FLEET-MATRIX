package com.fleetmatrix.route.provider;

import java.util.List;

public interface RoutingProvider {

    RouteResult route(List<RoutePoint> points);
}
