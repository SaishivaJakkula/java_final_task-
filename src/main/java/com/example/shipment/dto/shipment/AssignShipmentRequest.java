package com.example.shipment.dto.shipment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** {@code loaderId} is optional. */
public record AssignShipmentRequest(@NotNull @Positive Long vehicleId, @NotNull @Positive Long driverId,
                                    @Positive Long loaderId) {
}
