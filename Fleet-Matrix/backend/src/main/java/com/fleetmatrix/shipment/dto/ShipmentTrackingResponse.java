package com.fleetmatrix.shipment.dto;

import com.fleetmatrix.shipment.domain.ShipmentEvent;
import com.fleetmatrix.shipment.domain.ShipmentStop;
import java.util.List;

public record ShipmentTrackingResponse(
        ShipmentResponse shipment,
        List<ShipmentStop> stops,
        List<ShipmentEvent> events) {
}
