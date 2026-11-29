package com.fleetmatrix.driver.dto;

import java.util.UUID;

public record AssignDriverRequest(UUID vehicleId, UUID shipmentId) {
}
