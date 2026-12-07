package com.example.shipment.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VehicleTest {

    @Test
    void eachTypeHasItsOwnLimitsAndCosts() {
        Vehicle truck = VehicleType.TRUCK.create("TS09TR1001");
        Vehicle bike = VehicleType.BIKE.create("TS09BK3001");

        assertThat(truck).isInstanceOf(Truck.class);
        assertThat(bike.getType()).isEqualTo(VehicleType.BIKE);
        assertThat(bike.canCarry(new BigDecimal("8"))).isTrue();
        assertThat(bike.canCarry(new BigDecimal("12"))).as("over the bike's parcel limit").isFalse();
        assertThat(truck.canCarry(new BigDecimal("12"))).isTrue();

        // base charge + cost per km x distance
        assertThat(truck.estimateTripCost(new BigDecimal("100"))).isEqualByComparingTo("2300.00");
        assertThat(bike.estimateTripCost(new BigDecimal("10"))).isEqualByComparingTo("90.00");
    }

    @Test
    void loadIsAddedAndReleased() {
        Vehicle van = new Van("TS09VN2001");
        van.addLoad(new BigDecimal("400"));
        van.addLoad(new BigDecimal("400"));
        assertThat(van.getAvailableCapacityKg()).isEqualByComparingTo("700");

        van.releaseLoad(new BigDecimal("400"));
        assertThat(van.getCurrentLoadKg()).isEqualByComparingTo("400");
        van.releaseLoad(new BigDecimal("999"));
        assertThat(van.getCurrentLoadKg()).isEqualByComparingTo("0");
    }

    @Test
    void cannotOverload() {
        Vehicle van = new Van("TS09VN2001");
        van.addLoad(new BigDecimal("500"));
        van.addLoad(new BigDecimal("500"));
        van.addLoad(new BigDecimal("400"));
        assertThatThrownBy(() -> van.addLoad(new BigDecimal("200"))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void inactiveVehicleCarriesNothing() {
        Vehicle truck = new Truck("TS09TR1001");
        truck.deactivate();
        assertThat(truck.canCarry(BigDecimal.ONE)).isFalse();
    }
}
