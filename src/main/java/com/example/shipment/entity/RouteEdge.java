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

/** A one-way road connection between two hubs. */
@Entity
@Table(name = "route_edges")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RouteEdge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_hub_id", nullable = false)
    private Hub fromHub;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_hub_id", nullable = false)
    private Hub toHub;

    @Column(name = "distance_km", nullable = false)
    private BigDecimal distanceKm;

    @Column(name = "eta_minutes", nullable = false)
    private int etaMinutes;

    public RouteEdge(Hub fromHub, Hub toHub, BigDecimal distanceKm, int etaMinutes) {
        this.fromHub = fromHub;
        this.toHub = toHub;
        this.distanceKm = distanceKm;
        this.etaMinutes = etaMinutes;
    }
}
