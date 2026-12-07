package com.example.shipment.dto.route;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RouteEdgeRequest(
        @NotNull @Positive Long fromHubId,
        @NotNull @Positive Long toHubId,
        @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal distanceKm,
        @NotNull @Positive @Max(10080) Integer etaMinutes) {
}
