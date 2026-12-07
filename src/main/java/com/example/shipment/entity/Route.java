package com.example.shipment.entity;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A planned journey: an ordered list of stops from a source hub to a destination hub. */
@Entity
@Table(name = "routes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_hub_id", nullable = false)
    private Hub sourceHub;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_hub_id", nullable = false)
    private Hub destinationHub;

    @Enumerated(EnumType.STRING)
    @Column(name = "optimized_by", nullable = false, length = 10)
    private RouteCriterion optimizedBy;

    @Column(name = "total_distance_km", nullable = false)
    private BigDecimal totalDistanceKm;

    @Column(name = "total_eta_minutes", nullable = false)
    private int totalEtaMinutes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequence ASC")
    private List<RouteStop> stops = new ArrayList<>();

    public Route(Hub sourceHub, Hub destinationHub, RouteCriterion optimizedBy, BigDecimal totalDistanceKm,
                 int totalEtaMinutes, Instant createdAt) {
        this.sourceHub = sourceHub;
        this.destinationHub = destinationHub;
        this.optimizedBy = optimizedBy;
        this.totalDistanceKm = totalDistanceKm;
        this.totalEtaMinutes = totalEtaMinutes;
        this.createdAt = createdAt;
    }

    /** Appends the next stop; the first stop is the source hub with zero distance and time. */
    public void addStop(Hub hub, BigDecimal distanceFromPreviousKm, int etaFromPreviousMinutes) {
        stops.add(new RouteStop(this, stops.size() + 1, hub, distanceFromPreviousKm, etaFromPreviousMinutes));
    }

    public List<RouteStop> getStops() {
        return Collections.unmodifiableList(stops);
    }
}
