package com.example.shipment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Base class for every vehicle. Sub-classes decide the parts that differ by type
 * (largest parcel, dispatch charge); the load and cost rules are shared here.
 */
@Entity
@Table(name = "vehicles")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "vehicle_type", length = 10)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "registration_number", nullable = false, unique = true, length = 15)
    private String registrationNumber;

    @Column(name = "capacity_kg", nullable = false)
    private BigDecimal capacityKg;

    @Column(name = "current_load_kg", nullable = false)
    private BigDecimal currentLoadKg = BigDecimal.ZERO;

    @Column(name = "cost_per_km", nullable = false)
    private BigDecimal costPerKm;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private long version;

    protected Vehicle(String registrationNumber, BigDecimal capacityKg, BigDecimal costPerKm) {
        this.registrationNumber = registrationNumber;
        this.capacityKg = capacityKg;
        this.costPerKm = costPerKm;
    }

    public abstract VehicleType getType();

    /** Heaviest single shipment this kind of vehicle may take. */
    public abstract BigDecimal getMaxParcelWeightKg();

    /** Fixed charge for sending this kind of vehicle on a trip. */
    protected abstract BigDecimal getBaseCharge();

    public BigDecimal getAvailableCapacityKg() {
        return capacityKg.subtract(currentLoadKg);
    }

    public boolean canCarry(BigDecimal weightKg) {
        return active
                && weightKg.compareTo(getMaxParcelWeightKg()) <= 0
                && weightKg.compareTo(getAvailableCapacityKg()) <= 0;
    }

    public void addLoad(BigDecimal weightKg) {
        if (!canCarry(weightKg)) {
            throw new IllegalStateException("Vehicle " + registrationNumber + " cannot carry " + weightKg + " kg");
        }
        currentLoadKg = currentLoadKg.add(weightKg);
    }

    public void releaseLoad(BigDecimal weightKg) {
        currentLoadKg = currentLoadKg.subtract(weightKg).max(BigDecimal.ZERO);
    }

    public BigDecimal estimateTripCost(BigDecimal distanceKm) {
        return getBaseCharge().add(costPerKm.multiply(distanceKm)).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean hasLoad() {
        return currentLoadKg.signum() > 0;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }
}
