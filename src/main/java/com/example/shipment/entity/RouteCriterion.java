package com.example.shipment.entity;

/** What the route planner minimises. Each constant supplies its own edge weight. */
public enum RouteCriterion {
    /** Shortest total distance (also the cheapest, since cost is per km). */
    DISTANCE {
        @Override
        public double weight(RouteEdge edge) {
            return edge.getDistanceKm().doubleValue();
        }
    },
    /** Fastest total travel time. */
    TIME {
        @Override
        public double weight(RouteEdge edge) {
            return edge.getEtaMinutes();
        }
    };

    public abstract double weight(RouteEdge edge);
}
