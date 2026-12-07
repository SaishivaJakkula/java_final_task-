package com.example.shipment.dto.route;

import com.example.shipment.entity.Route;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.entity.RouteStop;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** A route with its ordered stops. {@code id} is null for a plan that has not been saved. */
public record RouteResponse(Long id, String sourceHub, String destinationHub, RouteCriterion optimizedBy,
                            BigDecimal totalDistanceKm, int totalEtaMinutes, List<Stop> stops) {

    public record Stop(int sequence, Long hubId, String hub, String city, BigDecimal distanceFromPreviousKm,
                       int etaFromPreviousMinutes, BigDecimal cumulativeDistanceKm, int cumulativeEtaMinutes) {
    }

    /** Call inside a transaction: reads the stops and their hubs. */
    public static RouteResponse from(Route route) {
        List<Stop> stops = new ArrayList<>();
        BigDecimal distance = BigDecimal.ZERO;
        int eta = 0;
        for (RouteStop stop : route.getStops()) {
            distance = distance.add(stop.getDistanceFromPreviousKm());
            eta += stop.getEtaFromPreviousMinutes();
            stops.add(new Stop(stop.getSequence(), stop.getHub().getId(), stop.getHub().getName(),
                    stop.getHub().getCity(), stop.getDistanceFromPreviousKm(), stop.getEtaFromPreviousMinutes(),
                    distance, eta));
        }
        return new RouteResponse(route.getId(), route.getSourceHub().getName(), route.getDestinationHub().getName(),
                route.getOptimizedBy(), route.getTotalDistanceKm(), route.getTotalEtaMinutes(), List.copyOf(stops));
    }
}
