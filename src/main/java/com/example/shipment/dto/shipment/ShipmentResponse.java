package com.example.shipment.dto.shipment;

import com.example.shipment.entity.Priority;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipmentResponse(
        String trackingId,
        String sender,
        String receiver,
        BigDecimal weightKg,
        Priority priority,
        ShipmentStatus status,
        HubSummary sourceHub,
        HubSummary destinationHub,
        Long routeId,
        BigDecimal plannedDistanceKm,
        int plannedEtaMinutes,
        Instant expectedDeliveryAt,
        AssignmentSummary assignment,
        Instant createdAt,
        Instant deliveredAt) {

    public record HubSummary(Long id, String name, String city) {
    }

    public record AssignmentSummary(Long vehicleId, String vehicleRegistration, Long driverId, String driverName,
                                    Long loaderId, String loaderName, BigDecimal estimatedCost, Instant assignedAt) {
    }

    /** Call inside a transaction: reads the shipment's hubs, vehicle and driver. */
    public static ShipmentResponse from(Shipment s) {
        AssignmentSummary assignment = s.getVehicle() == null ? null : new AssignmentSummary(
                s.getVehicle().getId(), s.getVehicle().getRegistrationNumber(),
                s.getDriver().getId(), s.getDriver().getName(),
                s.getLoader() == null ? null : s.getLoader().getId(),
                s.getLoader() == null ? null : s.getLoader().getName(),
                s.getEstimatedCost(), s.getAssignedAt());
        return new ShipmentResponse(s.getTrackingId(), s.getSender(), s.getReceiver(), s.getWeightKg(),
                s.getPriority(), s.getStatus(),
                new HubSummary(s.getSourceHub().getId(), s.getSourceHub().getName(), s.getSourceHub().getCity()),
                new HubSummary(s.getDestinationHub().getId(), s.getDestinationHub().getName(), s.getDestinationHub().getCity()),
                s.getRoute().getId(), s.getPlannedDistanceKm(), s.getPlannedEtaMinutes(), s.getExpectedDeliveryAt(), assignment,
                s.getCreatedAt(), s.getDeliveredAt());
    }
}
