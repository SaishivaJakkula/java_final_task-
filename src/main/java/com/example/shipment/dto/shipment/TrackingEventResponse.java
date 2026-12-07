package com.example.shipment.dto.shipment;

import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.entity.TrackingEvent;

import java.time.Instant;

public record TrackingEventResponse(ShipmentStatus status, String location, String description, Instant eventTime) {

    public static TrackingEventResponse from(TrackingEvent e) {
        return new TrackingEventResponse(e.getStatus(), e.getLocation(), e.getDescription(), e.getEventTime());
    }
}
