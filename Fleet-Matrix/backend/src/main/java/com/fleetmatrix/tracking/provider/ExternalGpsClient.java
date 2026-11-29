package com.fleetmatrix.tracking.provider;

import com.fleetmatrix.tracking.dto.GpsReadingRequest;
import java.util.UUID;

public interface ExternalGpsClient {

    GpsReadingRequest poll(UUID vehicleId);
}
