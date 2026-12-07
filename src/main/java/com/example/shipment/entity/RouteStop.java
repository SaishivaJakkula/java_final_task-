package com.example.shipment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.math.BigDecimal;

/** One hub on a route, with the distance and travel time from the previous stop. */
@Entity
@Table(name = "route_stops")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(name = "stop_sequence", nullable = false)
    private int sequence;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hub_id", nullable = false)
    private Hub hub;

    @Column(name = "distance_from_previous_km", nullable = false)
    private BigDecimal distanceFromPreviousKm;

    @Column(name = "eta_from_previous_minutes", nullable = false)
    private int etaFromPreviousMinutes;

    RouteStop(Route route, int sequence, Hub hub, BigDecimal distanceFromPreviousKm, int etaFromPreviousMinutes) {
        this.route = route;
        this.sequence = sequence;
        this.hub = hub;
        this.distanceFromPreviousKm = distanceFromPreviousKm;
        this.etaFromPreviousMinutes = etaFromPreviousMinutes;
    }
}
