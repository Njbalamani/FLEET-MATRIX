package com.fleetmatrix.fleet.dto;

public record VehicleAvailabilityResponse(
        long total,
        long available,
        long inService,
        long onTrip,
        long outOfService) {
}
