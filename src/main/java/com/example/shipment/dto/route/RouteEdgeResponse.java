package com.example.shipment.dto.route;

import com.example.shipment.entity.RouteEdge;

import java.math.BigDecimal;

public record RouteEdgeResponse(Long id, Long fromHubId, String fromHub, Long toHubId, String toHub,
                                BigDecimal distanceKm, int etaMinutes) {

    public static RouteEdgeResponse from(RouteEdge edge) {
        return new RouteEdgeResponse(edge.getId(), edge.getFromHub().getId(), edge.getFromHub().getName(),
                edge.getToHub().getId(), edge.getToHub().getName(), edge.getDistanceKm(), edge.getEtaMinutes());
    }
}
