package com.example.shipment.dto.shipment;

import com.example.shipment.entity.ShipmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusUpdateRequest(
        @NotNull ShipmentStatus status,
        @Size(max = 150) String location,
        @Size(max = 255) String description) {
}
