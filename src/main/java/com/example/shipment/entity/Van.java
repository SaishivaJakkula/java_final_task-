package com.example.shipment.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Light commercial van for city and regional deliveries. */
@Entity
@DiscriminatorValue("VAN")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Van extends Vehicle {

    private static final BigDecimal CAPACITY_KG = new BigDecimal("1500");
    private static final BigDecimal COST_PER_KM = new BigDecimal("12.00");
    private static final BigDecimal MAX_PARCEL_KG = new BigDecimal("500");
    private static final BigDecimal BASE_CHARGE = new BigDecimal("200.00");

    public Van(String registrationNumber) {
        super(registrationNumber, CAPACITY_KG, COST_PER_KM);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.VAN;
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
