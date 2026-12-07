package com.example.shipment.dto.vehicle;

import com.example.shipment.entity.Vehicle;
import com.example.shipment.entity.VehicleType;

import java.math.BigDecimal;

public record VehicleResponse(Long id, String registrationNumber, VehicleType type, BigDecimal capacityKg,
                              BigDecimal currentLoadKg, BigDecimal availableCapacityKg,
                              BigDecimal maxParcelWeightKg, BigDecimal costPerKm, boolean active) {

    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(v.getId(), v.getRegistrationNumber(), v.getType(), v.getCapacityKg(),
                v.getCurrentLoadKg(), v.getAvailableCapacityKg(), v.getMaxParcelWeightKg(), v.getCostPerKm(),
                v.isActive());
    }
}
