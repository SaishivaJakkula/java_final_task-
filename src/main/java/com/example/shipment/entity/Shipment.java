package com.example.shipment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "shipments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_id", nullable = false, unique = true, length = 20)
    private String trackingId;

    @Column(nullable = false, length = 100)
    private String sender;

    @Column(nullable = false, length = 100)
    private String receiver;

    @Column(name = "weight_kg", nullable = false)
    private BigDecimal weightKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShipmentStatus status = ShipmentStatus.CREATED;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_hub_id", nullable = false)
    private Hub sourceHub;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_hub_id", nullable = false)
    private Hub destinationHub;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(name = "expected_delivery_at", nullable = false)
    private Instant expectedDeliveryAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loader_id")
    private Loader loader;

    @Column(name = "estimated_cost")
    private BigDecimal estimatedCost;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Version
    private long version;

    public Shipment(String trackingId, String sender, String receiver, BigDecimal weightKg, Priority priority,
                    Route route, Instant expectedDeliveryAt, Instant createdAt) {
        this.trackingId = trackingId;
        this.sender = sender;
        this.receiver = receiver;
        this.weightKg = weightKg;
        this.priority = priority;
        this.route = Objects.requireNonNull(route);
        this.sourceHub = route.getSourceHub();
        this.destinationHub = route.getDestinationHub();
        this.expectedDeliveryAt = expectedDeliveryAt;
        this.createdAt = createdAt;
    }

    /** Loads the shipment onto a vehicle with a driver (and optionally a loader). Only a CREATED shipment can be assigned. */
    public void assign(Vehicle vehicle, Driver driver, Loader loader, BigDecimal estimatedCost, Instant at) {
        if (status != ShipmentStatus.CREATED) {
            throw new IllegalStateException("Shipment " + trackingId + " is already " + status);
        }
        this.vehicle = Objects.requireNonNull(vehicle);
        this.driver = Objects.requireNonNull(driver);
        this.loader = loader;
        this.estimatedCost = estimatedCost;
        this.assignedAt = at;
        this.status = ShipmentStatus.PACKED;
    }

    public void moveTo(ShipmentStatus next, Instant at) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("Invalid status change: " + status + " -> " + next);
        }
        this.status = next;
        if (next == ShipmentStatus.DELIVERED) {
            this.deliveredAt = at;
        }
    }

    public BigDecimal getPlannedDistanceKm() {
        return route.getTotalDistanceKm();
    }

    public int getPlannedEtaMinutes() {
        return route.getTotalEtaMinutes();
    }

    public boolean isAssignedTo(Long driverId) {
        return driver != null && driverId != null && driverId.equals(driver.getId());
    }

    public boolean isDelayed(Instant now) {
        if (status == ShipmentStatus.DELIVERED) {
            return deliveredAt != null && deliveredAt.isAfter(expectedDeliveryAt);
        }
        return status != ShipmentStatus.FAILED && now.isAfter(expectedDeliveryAt);
    }
}
