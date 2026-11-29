package com.fleetmatrix.shipment.domain;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ShipmentStatus {

    public static final String CREATED = "CREATED";
    public static final String SCHEDULED = "SCHEDULED";
    public static final String PICKED_UP = "PICKED_UP";
    public static final String IN_TRANSIT = "IN_TRANSIT";
    public static final String DELIVERED = "DELIVERED";
    public static final String EXCEPTION = "EXCEPTION";
    public static final String CANCELLED = "CANCELLED";

    private static final Map<String, Integer> FORWARD_ORDER = Map.of(
            CREATED, 0,
            SCHEDULED, 1,
            PICKED_UP, 2,
            IN_TRANSIT, 3,
            DELIVERED, 4);

    private static final Set<String> TERMINAL = Set.of(DELIVERED, EXCEPTION, CANCELLED);

    private ShipmentStatus() {
    }

    public static boolean canTransition(String from, String to) {
        String source = normalize(from);
        String target = normalize(to);
        if (source == null || target == null || source.equals(target)) {
            return false;
        }
        if (EXCEPTION.equals(target)) {
            return !TERMINAL.contains(source) && FORWARD_ORDER.containsKey(source);
        }
        if (CANCELLED.equals(target)) {
            return CREATED.equals(source) || SCHEDULED.equals(source);
        }
        if (DELIVERED.equals(target)) {
            return IN_TRANSIT.equals(source) || PICKED_UP.equals(source);
        }
        Integer sourceOrder = FORWARD_ORDER.get(source);
        Integer targetOrder = FORWARD_ORDER.get(target);
        return sourceOrder != null && targetOrder != null && targetOrder > sourceOrder && !TERMINAL.contains(source);
    }

    public static boolean isTerminal(String status) {
        String normalized = normalize(status);
        return normalized != null && TERMINAL.contains(normalized);
    }

    public static String normalize(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return status.trim().toUpperCase(Locale.ROOT);
    }
}
