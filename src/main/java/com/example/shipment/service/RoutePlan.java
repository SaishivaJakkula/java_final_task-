package com.example.shipment.service;

import com.example.shipment.dto.route.RouteResponse;
import com.example.shipment.entity.Hub;
import com.example.shipment.entity.Route;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.entity.RouteEdge;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Result of a route search before it is saved: hubs in travel order and the road taken for each leg
 * ({@code legs.get(i)} goes from {@code hubs.get(i)} to {@code hubs.get(i + 1)}).
 */
public record RoutePlan(RouteCriterion criterion, List<Hub> hubs, List<RouteEdge> legs,
                        BigDecimal distanceKm, int etaMinutes) {

    public Hub source() {
        return hubs.get(0);
    }

    public Hub destination() {
        return hubs.get(hubs.size() - 1);
    }

    /** Converts the plan into a Route entity with one stop per hub (not yet saved). */
    public Route toRoute(Instant createdAt) {
        Route route = new Route(source(), destination(), criterion, distanceKm, etaMinutes, createdAt);
        route.addStop(source(), BigDecimal.ZERO, 0);
        for (int i = 0; i < legs.size(); i++) {
            route.addStop(hubs.get(i + 1), legs.get(i).getDistanceKm(), legs.get(i).getEtaMinutes());
        }
        return route;
    }

    /** Response for a plan that has not been saved (id is null). */
    public RouteResponse toResponse() {
        List<RouteResponse.Stop> stops = new ArrayList<>();
        stops.add(new RouteResponse.Stop(1, source().getId(), source().getName(), source().getCity(),
                BigDecimal.ZERO, 0, BigDecimal.ZERO, 0));
        BigDecimal distance = BigDecimal.ZERO;
        int eta = 0;
        for (int i = 0; i < legs.size(); i++) {
            RouteEdge leg = legs.get(i);
            Hub hub = hubs.get(i + 1);
            distance = distance.add(leg.getDistanceKm());
            eta += leg.getEtaMinutes();
            stops.add(new RouteResponse.Stop(i + 2, hub.getId(), hub.getName(), hub.getCity(),
                    leg.getDistanceKm(), leg.getEtaMinutes(), distance, eta));
        }
        return new RouteResponse(null, source().getName(), destination().getName(), criterion, distanceKm,
                etaMinutes, List.copyOf(stops));
    }
}
