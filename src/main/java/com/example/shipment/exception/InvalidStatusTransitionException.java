package com.example.shipment.exception;

import com.example.shipment.entity.ShipmentStatus;

/** A status change that skips or reverses a lifecycle step, e.g. CREATED -> DELIVERED (409). */
public class InvalidStatusTransitionException extends ConflictException {

    public InvalidStatusTransitionException(ShipmentStatus from, ShipmentStatus to) {
        super("Invalid status change " + from + " -> " + to + ". Allowed next: " + from.nextStatuses());
    }
}
