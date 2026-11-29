package com.fleetmatrix.route.dto;

import java.time.Instant;
import java.util.UUID;

public record EtaResponse(
        UUID routeId,
        int stopSequence,
        Instant eta,
        double cumulativeDistanceKm,
        double cumulativeDurationMin) {
}
