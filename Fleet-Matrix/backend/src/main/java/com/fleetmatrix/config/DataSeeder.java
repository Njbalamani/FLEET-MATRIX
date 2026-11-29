package com.fleetmatrix.config;

import com.fleetmatrix.auth.domain.Tenant;
import com.fleetmatrix.auth.domain.TenantRepository;
import com.fleetmatrix.auth.domain.User;
import com.fleetmatrix.auth.domain.UserRepository;
import com.fleetmatrix.auth.Roles;
import com.fleetmatrix.common.NoTenantFilter;
import com.fleetmatrix.common.TenantContext;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "fleetmatrix.bootstrap.enabled", havingValue = "true")
@NoTenantFilter
public class DataSeeder implements CommandLineRunner {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${fleetmatrix.bootstrap.tenant-id}")
    private UUID tenantId;

    @Value("${fleetmatrix.bootstrap.tenant-name}")
    private String tenantName;

    @Value("${fleetmatrix.bootstrap.admin-email}")
    private String adminEmail;

    @Value("${fleetmatrix.bootstrap.admin-password}")
    private String adminPassword;

    public DataSeeder(TenantRepository tenantRepository, UserRepository userRepository,
                      PasswordEncoder passwordEncoder) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Tenant tenant = tenantRepository.findById(tenantId).orElseGet(() -> {
            Tenant created = new Tenant();
            created.setId(tenantId);
            created.setName(tenantName);
            created.setSlug(tenantName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
            created.setActive(true);
            return tenantRepository.save(created);
        });
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            TenantContext.set(tenant.getId());
            User admin = new User();
            admin.setEmail(adminEmail.toLowerCase(Locale.ROOT));
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setFullName("FleetMatrix Administrator");
            admin.setRoles(new LinkedHashSet<>(java.util.List.of(Roles.TENANT_ADMIN, Roles.FLEET_MANAGER)));
            admin.setActive(true);
            userRepository.save(admin);
            TenantContext.clear();
        }
    }
}
