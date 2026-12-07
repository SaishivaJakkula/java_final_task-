package com.example.shipment.dto.report;

import com.example.shipment.entity.ShipmentStatus;

public record StatusCount(ShipmentStatus status, Long count) {
}
