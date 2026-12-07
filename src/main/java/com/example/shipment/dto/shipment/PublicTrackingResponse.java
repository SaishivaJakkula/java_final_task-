package com.example.shipment.dto.shipment;

import com.example.shipment.entity.ShipmentStatus;

import java.time.Instant;
import java.util.List;

/** What anyone with a tracking ID may see: no names, weights or costs. */
public record PublicTrackingResponse(String trackingId, ShipmentStatus status, String fromCity, String toCity,
                                     Instant expectedDeliveryAt, Instant deliveredAt,
                                     List<TrackingEventResponse> events) {
}
