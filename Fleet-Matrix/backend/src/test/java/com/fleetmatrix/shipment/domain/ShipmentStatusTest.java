package com.fleetmatrix.shipment.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShipmentStatusTest {

    @Test
    void allowsForwardTransitions() {
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.SCHEDULED));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.SCHEDULED, ShipmentStatus.PICKED_UP));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.PICKED_UP, ShipmentStatus.IN_TRANSIT));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.IN_TRANSIT));
    }

    @Test
    void allowsExceptionFromAnyNonTerminalStatus() {
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.EXCEPTION));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.SCHEDULED, ShipmentStatus.EXCEPTION));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.PICKED_UP, ShipmentStatus.EXCEPTION));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.IN_TRANSIT, ShipmentStatus.EXCEPTION));
    }

    @Test
    void allowsCancellationOnlyFromCreatedOrScheduled() {
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.CANCELLED));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.SCHEDULED, ShipmentStatus.CANCELLED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.PICKED_UP, ShipmentStatus.CANCELLED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.IN_TRANSIT, ShipmentStatus.CANCELLED));
    }

    @Test
    void allowsDeliveryOnlyFromTransitOrPickedUp() {
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.IN_TRANSIT, ShipmentStatus.DELIVERED));
        assertTrue(ShipmentStatus.canTransition(ShipmentStatus.PICKED_UP, ShipmentStatus.DELIVERED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.DELIVERED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.SCHEDULED, ShipmentStatus.DELIVERED));
    }

    @Test
    void rejectsBackwardAndTerminalTransitions() {
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.IN_TRANSIT, ShipmentStatus.PICKED_UP));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.PICKED_UP, ShipmentStatus.CREATED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.DELIVERED, ShipmentStatus.IN_TRANSIT));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.CANCELLED, ShipmentStatus.CREATED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.EXCEPTION, ShipmentStatus.IN_TRANSIT));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.CREATED, ShipmentStatus.CREATED));
    }

    @Test
    void normalizesStatusValues() {
        assertTrue(ShipmentStatus.canTransition(" created ", "scheduled"));
        assertFalse(ShipmentStatus.canTransition(null, ShipmentStatus.SCHEDULED));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.CREATED, "  "));
        assertFalse(ShipmentStatus.canTransition(ShipmentStatus.CREATED, "UNKNOWN"));
    }
}
