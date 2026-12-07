package com.example.shipment.dto.route;

import com.example.shipment.entity.Route;
import com.example.shipment.entity.RouteCriterion;

import java.math.BigDecimal;
import java.time.Instant;

/** Route without its stops, for list pages. */
public record RouteSummaryResponse(Long id, String sourceHub, String destinationHub, RouteCriterion optimizedBy,
                                   BigDecimal totalDistanceKm, int totalEtaMinutes, Instant createdAt) {

    public static RouteSummaryResponse from(Route r) {
        return new RouteSummaryResponse(r.getId(), r.getSourceHub().getName(), r.getDestinationHub().getName(),
                r.getOptimizedBy(), r.getTotalDistanceKm(), r.getTotalEtaMinutes(), r.getCreatedAt());
    }
}
