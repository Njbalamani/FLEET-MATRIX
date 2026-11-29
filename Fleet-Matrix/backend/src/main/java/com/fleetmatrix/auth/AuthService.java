package com.fleetmatrix.auth;

import com.fleetmatrix.auth.domain.Tenant;
import com.fleetmatrix.auth.domain.TenantRepository;
import com.fleetmatrix.auth.domain.User;
import com.fleetmatrix.auth.domain.UserRepository;
import com.fleetmatrix.auth.dto.CreateUserRequest;
import com.fleetmatrix.auth.dto.LoginRequest;
import com.fleetmatrix.auth.dto.LoginResponse;
import com.fleetmatrix.auth.dto.RefreshRequest;
import com.fleetmatrix.auth.dto.UserResponse;
import com.fleetmatrix.auth.security.AuthenticatedPrincipal;
import com.fleetmatrix.auth.security.JwtService;
import com.fleetmatrix.common.ApiException;
import com.fleetmatrix.common.NoTenantFilter;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.common.audit.AuditService;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@NoTenantFilter
public class AuthService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, TenantRepository tenantRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, AuditService auditService) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ApiException(401, "Invalid email or password"));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(401, "Invalid email or password");
        }
        Tenant tenant = tenantRepository.findById(user.getTenantId())
                .orElseThrow(() -> new ApiException(403, "Tenant is not available"));
        if (!tenant.isActive()) {
            throw new ApiException(403, "Tenant is not active");
        }
        return buildResponse(user, tenant);
    }

    public LoginResponse refresh(RefreshRequest request) {
        JwtService.TokenClaims claims;
        try {
            claims = jwtService.parse(request.refreshToken());
        } catch (Exception ex) {
            throw new ApiException(401, "Invalid refresh token");
        }
        if (!"refresh".equals(claims.tokenType())) {
            throw new ApiException(401, "An access token cannot be used for refresh");
        }
        User user = userRepository.findByEmailIgnoreCase(claims.subject())
                .orElseThrow(() -> new ApiException(401, "Invalid refresh token"));
        if (!user.isActive() || !user.getTenantId().equals(claims.tenantId())) {
            throw new ApiException(401, "Invalid refresh token");
        }
        Tenant tenant = tenantRepository.findById(user.getTenantId())
                .orElseThrow(() -> new ApiException(403, "Tenant is not available"));
        return buildResponse(user, tenant);
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        AuthenticatedPrincipal principal = currentPrincipal();
        User user = userRepository.findByEmailIgnoreCase(principal.email())
                .filter(found -> found.getTenantId().equals(principal.tenantId()))
                .orElseThrow(() -> new ApiException(404, "User not found"));
        return toResponse(user);
    }

    public UserResponse createUser(CreateUserRequest request) {
        AuthenticatedPrincipal principal = currentPrincipal();
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(409, "Email is already registered");
        }
        TenantContext.set(principal.tenantId());
        User user = new User();
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRoles(normalizeRoles(request.roles()));
        user.setActive(true);
        User saved = userRepository.save(user);
        auditService.record("USER_CREATED", "User", saved.getId(),
                Map.of("email", saved.getEmail(), "roles", saved.getRoles()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        AuthenticatedPrincipal principal = currentPrincipal();
        return userRepository.findAll().stream()
                .filter(user -> user.getTenantId().equals(principal.tenantId()))
                .map(this::toResponse)
                .toList();
    }

    private LoginResponse buildResponse(User user, Tenant tenant) {
        List<String> roles = List.copyOf(user.getRoles());
        return new LoginResponse(
                jwtService.generateAccessToken(user.getTenantId(), user.getEmail(), roles),
                jwtService.generateRefreshToken(user.getTenantId(), user.getEmail()),
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                tenant.getId(),
                tenant.getName(),
                roles);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getTenantId(), user.getEmail(),
                user.getFullName(), List.copyOf(user.getRoles()), user.isActive());
    }

    private LinkedHashSet<String> normalizeRoles(Iterable<String> roles) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String role : roles) {
            String value = role.trim().toUpperCase();
            if (value.isBlank()) {
                continue;
            }
            normalized.add(value.startsWith("ROLE_") ? value : "ROLE_" + value);
        }
        if (normalized.isEmpty()) {
            throw new ApiException(400, "At least one role is required");
        }
        return normalized;
    }

    private AuthenticatedPrincipal currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedPrincipal principal)) {
            throw new ApiException(401, "Authentication required");
        }
        return principal;
    }
}
