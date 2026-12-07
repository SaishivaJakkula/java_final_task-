package com.example.shipment.dto.shipment;

import com.example.shipment.entity.Priority;
import com.example.shipment.entity.RouteCriterion;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateShipmentRequest(
        @NotBlank @Size(max = 100) String sender,
        @NotBlank @Size(max = 100) String receiver,
        @NotNull @Positive @DecimalMax("10000.00") @Digits(integer = 5, fraction = 2) BigDecimal weightKg,
        @NotNull Priority priority,
        @NotNull @Positive Long sourceHubId,
        @NotNull @Positive Long destinationHubId,
        RouteCriterion optimizeBy) {

    /** Route planning minimises distance unless the caller asks for the fastest route. */
    public RouteCriterion criterion() {
        return optimizeBy == null ? RouteCriterion.DISTANCE : optimizeBy;
    }
}
