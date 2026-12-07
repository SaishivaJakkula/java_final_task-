package com.example.shipment.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Two-wheeler for small, fast last-mile parcels. */
@Entity
@DiscriminatorValue("BIKE")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bike extends Vehicle {

    private static final BigDecimal CAPACITY_KG = new BigDecimal("40");
    private static final BigDecimal COST_PER_KM = new BigDecimal("4.00");
    private static final BigDecimal MAX_PARCEL_KG = new BigDecimal("10");
    private static final BigDecimal BASE_CHARGE = new BigDecimal("50.00");

    public Bike(String registrationNumber) {
        super(registrationNumber, CAPACITY_KG, COST_PER_KM);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.BIKE;
    }

    @Override
    public BigDecimal getMaxParcelWeightKg() {
        return MAX_PARCEL_KG;
    }

    @Override
    protected BigDecimal getBaseCharge() {
        return BASE_CHARGE;
    }
}
