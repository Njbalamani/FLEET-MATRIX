package com.fleetmatrix.auth.dto;

import java.util.List;
import java.util.UUID;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UUID tenantId,
        String tenantName,
        List<String> roles) {
}
