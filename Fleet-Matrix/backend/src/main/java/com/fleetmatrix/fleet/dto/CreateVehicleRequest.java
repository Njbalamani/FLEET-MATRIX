package com.fleetmatrix.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record CreateVehicleRequest(
        @NotBlank String registrationNumber,
        String vin,
        String make,
        String model,
        Integer modelYear,
        String vehicleType,
        BigDecimal capacityKg,
        BigDecimal odometerKm,
        String gpsDeviceId) {
}
