package com.fleetmatrix.auth.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record AuthenticatedPrincipal(UUID tenantId, String email, List<String> roles) {
    public Collection<String> roleNames() {
        return roles;
    }
}
