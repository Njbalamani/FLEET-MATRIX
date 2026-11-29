package com.fleetmatrix.shipment.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record StopRequest(
        @NotBlank String locationName,
        Double latitude,
        Double longitude,
        String stopType,
        Instant plannedArrival) {
}
