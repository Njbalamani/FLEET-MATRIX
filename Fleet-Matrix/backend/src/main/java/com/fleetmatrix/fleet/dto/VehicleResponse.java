package com.fleetmatrix.fleet.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record VehicleResponse(
        UUID id,
        String registrationNumber,
        String vin,
        String make,
        String model,
        Integer modelYear,
        String vehicleType,
        BigDecimal capacityKg,
        BigDecimal odometerKm,
        String status,
        String gpsDeviceId,
        UUID currentDriverId) {
}
