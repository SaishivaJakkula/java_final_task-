package com.example.shipment.dto.route;

import com.example.shipment.entity.RouteCriterion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Plan and save a route. {@code optimizeBy} defaults to DISTANCE. */
public record RoutePlanRequest(@NotNull @Positive Long sourceHubId, @NotNull @Positive Long destinationHubId,
                               RouteCriterion optimizeBy) {
}
