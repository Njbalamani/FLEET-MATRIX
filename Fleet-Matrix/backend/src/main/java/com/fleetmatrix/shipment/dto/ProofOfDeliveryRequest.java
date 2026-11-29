package com.fleetmatrix.shipment.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record ProofOfDeliveryRequest(
        @NotBlank String documentUrl,
        @NotBlank String signature,
        Instant deliveredAt) {
}
