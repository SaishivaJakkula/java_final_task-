package com.example.shipment.dto.report;

import com.example.shipment.entity.Vehicle;
import com.example.shipment.entity.VehicleType;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record VehicleLoadResponse(Long vehicleId, String registrationNumber, VehicleType type,
                                  BigDecimal capacityKg, BigDecimal currentLoadKg, BigDecimal utilizationPercent,
                                  boolean active) {

    public static VehicleLoadResponse from(Vehicle v) {
        BigDecimal utilization = v.getCurrentLoadKg().multiply(BigDecimal.valueOf(100))
                .divide(v.getCapacityKg(), 1, RoundingMode.HALF_UP);
        return new VehicleLoadResponse(v.getId(), v.getRegistrationNumber(), v.getType(), v.getCapacityKg(),
                v.getCurrentLoadKg(), utilization, v.isActive());
    }
}
