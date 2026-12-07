package com.example.shipment.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Heavy goods vehicle for hub-to-hub line haul. */
@Entity
@DiscriminatorValue("TRUCK")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Truck extends Vehicle {

    private static final BigDecimal CAPACITY_KG = new BigDecimal("10000");
    private static final BigDecimal COST_PER_KM = new BigDecimal("18.00");
    private static final BigDecimal MAX_PARCEL_KG = new BigDecimal("10000");
    private static final BigDecimal BASE_CHARGE = new BigDecimal("500.00");

    public Truck(String registrationNumber) {
        super(registrationNumber, CAPACITY_KG, COST_PER_KM);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.TRUCK;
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
