package com.example.shipment.entity;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Shipment lifecycle. The allowed transitions live here so every caller uses the same rules.
 *
 * <pre>
 * CREATED -> PACKED -> IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED
 *                          |                |
 *                          +----> FAILED <--+
 * </pre>
 */
public enum ShipmentStatus {
    CREATED, PACKED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, FAILED;

    /** Statuses in which a shipment is on a vehicle and occupies its driver. */
    public static final Set<ShipmentStatus> ACTIVE = Collections.unmodifiableSet(EnumSet.of(PACKED, IN_TRANSIT, OUT_FOR_DELIVERY));

    /** Statuses after which nothing else can happen to a shipment. */
    public static final Set<ShipmentStatus> TERMINAL = Collections.unmodifiableSet(EnumSet.of(DELIVERED, FAILED));

    private static final Map<ShipmentStatus, Set<ShipmentStatus>> TRANSITIONS = new EnumMap<>(ShipmentStatus.class);

    static {
        TRANSITIONS.put(CREATED, EnumSet.of(PACKED));
        TRANSITIONS.put(PACKED, EnumSet.of(IN_TRANSIT));
        TRANSITIONS.put(IN_TRANSIT, EnumSet.of(OUT_FOR_DELIVERY, FAILED));
        TRANSITIONS.put(OUT_FOR_DELIVERY, EnumSet.of(DELIVERED, FAILED));
        TRANSITIONS.put(DELIVERED, EnumSet.noneOf(ShipmentStatus.class));
        TRANSITIONS.put(FAILED, EnumSet.noneOf(ShipmentStatus.class));
    }

    public boolean canMoveTo(ShipmentStatus next) {
        return next != null && TRANSITIONS.get(this).contains(next);
    }

    public Set<ShipmentStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean isTerminal() {
        return TERMINAL.contains(this);
    }
}
