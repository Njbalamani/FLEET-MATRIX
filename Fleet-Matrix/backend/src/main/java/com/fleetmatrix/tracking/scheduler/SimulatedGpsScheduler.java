package com.fleetmatrix.tracking.scheduler;

import com.fleetmatrix.auth.domain.Tenant;
import com.fleetmatrix.auth.domain.TenantRepository;
import com.fleetmatrix.common.TenantContext;
import com.fleetmatrix.fleet.domain.Vehicle;
import com.fleetmatrix.fleet.domain.VehicleRepository;
import com.fleetmatrix.tracking.domain.GpsReading;
import com.fleetmatrix.tracking.domain.GpsReadingRepository;
import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import com.fleetmatrix.tracking.service.TrackingService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fleetmatrix.gps.mode", havingValue = "SIMULATED", matchIfMissing = true)
public class SimulatedGpsScheduler {

    private static final Logger log = LoggerFactory.getLogger(SimulatedGpsScheduler.class);
    private static final double DEMO_LATITUDE = 40.7128;
    private static final double DEMO_LONGITUDE = -74.0060;
    private static final double MOVEMENT_DEGREES = 0.0002;
    private static final long TICK_MILLIS = 5000L;

    private final TenantRepository tenantRepository;
    private final VehicleRepository vehicleRepository;
    private final GpsReadingRepository gpsReadingRepository;
    private final TrackingService trackingService;

    public SimulatedGpsScheduler(TenantRepository tenantRepository,
                                 VehicleRepository vehicleRepository,
                                 GpsReadingRepository gpsReadingRepository,
                                 TrackingService trackingService) {
        this.tenantRepository = tenantRepository;
        this.vehicleRepository = vehicleRepository;
        this.gpsReadingRepository = gpsReadingRepository;
        this.trackingService = trackingService;
    }

    @Scheduled(fixedDelayString = "${fleetmatrix.gps.simulated-interval-ms:5000}")
    public void generateSimulatedReadings() {
        List<Tenant> tenants;
        try {
            tenants = tenantRepository.findAll();
        } catch (Exception ex) {
            log.error("Unable to load tenants for simulated GPS generation", ex);
            return;
        }
        for (Tenant tenant : tenants) {
            if (tenant == null || tenant.getId() == null) {
                continue;
            }
            UUID tenantId = tenant.getId();
            try {
                TenantContext.set(tenantId);
                List<Vehicle> vehicles = vehicleRepository.findAll();
                for (Vehicle vehicle : vehicles) {
                    if (vehicle == null || vehicle.getId() == null) {
                        continue;
                    }
                    generateForVehicle(tenantId, vehicle.getId());
                }
            } catch (Exception ex) {
                log.error("Unable to generate simulated GPS readings for tenant {}", tenantId, ex);
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void generateForVehicle(UUID tenantId, UUID vehicleId) {
        try {
            TenantContext.set(tenantId);
            Optional<GpsReading> last = gpsReadingRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
            double baseLatitude = last.map(GpsReading::getLatitude).orElse(DEMO_LATITUDE);
            double baseLongitude = last.map(GpsReading::getLongitude).orElse(DEMO_LONGITUDE);
            long tick = System.currentTimeMillis() / TICK_MILLIS;
            double seed = vehicleId.hashCode() / 1000.0 + tick * 0.1;
            double latitude = clampLatitude(baseLatitude + Math.sin(seed) * MOVEMENT_DEGREES);
            double longitude = clampLongitude(baseLongitude + Math.cos(seed) * MOVEMENT_DEGREES);
            BigDecimal speed = BigDecimal.valueOf(20.0 + Math.abs(Math.sin(seed)) * 10.0)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal heading = BigDecimal.valueOf((Math.abs(Math.cos(seed)) * 360.0) % 360.0)
                    .setScale(2, RoundingMode.HALF_UP);
            GpsReadingRequest request = new GpsReadingRequest(vehicleId, latitude, longitude, speed, heading,
                    Instant.now(), "SIMULATED");
            TenantContext.set(tenantId);
            trackingService.ingest(request);
        } catch (Exception ex) {
            log.warn("Failed to generate simulated GPS reading for vehicle {}", vehicleId, ex);
        }
    }

    private double clampLatitude(double value) {
        return Math.max(-90.0, Math.min(90.0, value));
    }

    private double clampLongitude(double value) {
        return Math.max(-180.0, Math.min(180.0, value));
    }
}
