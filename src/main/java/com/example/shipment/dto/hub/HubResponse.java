package com.example.shipment.dto.hub;

import com.example.shipment.entity.Hub;
import com.example.shipment.entity.HubType;

import java.math.BigDecimal;

public record HubResponse(Long id, String name, HubType type, String city, BigDecimal capacityKg) {

    public static HubResponse from(Hub hub) {
        return new HubResponse(hub.getId(), hub.getName(), hub.getType(), hub.getCity(), hub.getCapacityKg());
    }
}
