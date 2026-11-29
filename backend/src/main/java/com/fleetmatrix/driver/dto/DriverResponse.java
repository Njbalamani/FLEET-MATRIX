package com.fleetmatrix.driver.dto;

import java.time.LocalDate;
import java.util.UUID;

public record DriverResponse(
        UUID id,
        String employeeCode,
        String firstName,
        String lastName,
        String email,
        String phone,
        String licenseNumber,
        LocalDate licenseExpiry,
        String status,
        LocalDate joinedAt) {
}
