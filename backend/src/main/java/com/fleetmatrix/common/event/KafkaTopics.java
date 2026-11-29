package com.fleetmatrix.common.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class KafkaTopics {

    @Value("${fleetmatrix.kafka.topics.shipment-status}")
    private String shipmentStatus;

    @Value("${fleetmatrix.kafka.topics.tracking-updated}")
    private String trackingUpdated;

    @Value("${fleetmatrix.kafka.topics.notification}")
    private String notification;

    @Value("${fleetmatrix.kafka.topics.audit}")
    private String audit;

    public String getShipmentStatus() {
        return shipmentStatus;
    }

    public String getTrackingUpdated() {
        return trackingUpdated;
    }

    public String getNotification() {
        return notification;
    }

    public String getAudit() {
        return audit;
    }
}
