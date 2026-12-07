package com.example.shipment.dto.vehicle;

import com.example.shipment.entity.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VehicleRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z]{2}\\d{2}[A-Z]{1,3}\\d{4}$",
                message = "must be an Indian registration number such as TS09TR1001 (capital letters, no spaces)")
        String registrationNumber,
        @NotNull VehicleType type) {
}
