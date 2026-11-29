package com.fleetmatrix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
@EnableMethodSecurity
@EnableScheduling
@EnableAspectJAutoProxy
@EnableTransactionManagement(order = 1)
public class FleetMatrixApplication {

    public static void main(String[] args) {
        SpringApplication.run(FleetMatrixApplication.class, args);
    }
}
