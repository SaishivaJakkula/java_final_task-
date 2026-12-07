package com.example.shipment.dto.report;

import com.example.shipment.entity.Priority;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public record DelayedShipmentResponse(String trackingId, Priority priority, BigDecimal weightKg, ShipmentStatus status,
                                      String fromHub, String toHub, String vehicleRegistration,
                                      Instant expectedDeliveryAt, long minutesLate) {

    public static DelayedShipmentResponse from(Shipment s, Instant now) {
        return new DelayedShipmentResponse(s.getTrackingId(), s.getPriority(), s.getWeightKg(), s.getStatus(),
                s.getSourceHub().getName(), s.getDestinationHub().getName(),
                s.getVehicle() == null ? null : s.getVehicle().getRegistrationNumber(),
                s.getExpectedDeliveryAt(), Duration.between(s.getExpectedDeliveryAt(), now).toMinutes());
    }
}
