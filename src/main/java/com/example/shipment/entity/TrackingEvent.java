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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** One entry in a shipment's history. Events are only ever added, never changed. */
@Entity
@Table(name = "tracking_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipment_id", nullable = false, updatable = false)
    private Shipment shipment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private ShipmentStatus status;

    @Column(length = 150, updatable = false)
    private String location;

    @Column(length = 255, updatable = false)
    private String description;

    @Column(name = "event_time", nullable = false, updatable = false)
    private Instant eventTime;

    @Column(name = "created_by", length = 150, updatable = false)
    private String createdBy;

    public TrackingEvent(Shipment shipment, ShipmentStatus status, String location, String description,
                         String createdBy, Instant eventTime) {
        this.shipment = shipment;
        this.status = status;
        this.location = location;
        this.description = description;
        this.createdBy = createdBy;
        this.eventTime = eventTime;
    }
}
