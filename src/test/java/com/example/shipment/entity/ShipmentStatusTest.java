package com.example.shipment.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShipmentStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "CREATED, PACKED, true",
            "CREATED, IN_TRANSIT, false",
            "PACKED, IN_TRANSIT, true",
            "PACKED, DELIVERED, false",
            "IN_TRANSIT, OUT_FOR_DELIVERY, true",
            "IN_TRANSIT, FAILED, true",
            "OUT_FOR_DELIVERY, DELIVERED, true",
            "OUT_FOR_DELIVERY, FAILED, true",
            "DELIVERED, IN_TRANSIT, false",
            "FAILED, OUT_FOR_DELIVERY, false"
    })
    void followsTheLifecycle(ShipmentStatus from, ShipmentStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }

    @Test
    void activeAndTerminalGroups() {
        assertThat(ShipmentStatus.IN_TRANSIT.isActive()).isTrue();
        assertThat(ShipmentStatus.CREATED.isActive()).isFalse();
        assertThat(ShipmentStatus.DELIVERED.isTerminal()).isTrue();
        assertThat(ShipmentStatus.FAILED.nextStatuses()).isEmpty();
        assertThat(ShipmentStatus.CREATED.canMoveTo(null)).isFalse();
    }
}
