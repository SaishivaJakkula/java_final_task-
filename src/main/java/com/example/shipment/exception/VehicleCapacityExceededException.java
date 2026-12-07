package com.example.shipment.exception;

import java.math.BigDecimal;

/** The shipment would overload the vehicle, or is above the vehicle type's parcel limit (422). */
public class VehicleCapacityExceededException extends BusinessRuleException {

    public VehicleCapacityExceededException(String registration, BigDecimal availableKg, BigDecimal weightKg) {
        super("Vehicle " + registration + " has only " + availableKg + " kg free; this shipment weighs " + weightKg + " kg");
    }

    public VehicleCapacityExceededException(String vehicleType, BigDecimal maxParcelKg, BigDecimal weightKg, boolean parcelLimit) {
        super("A " + vehicleType + " takes parcels up to " + maxParcelKg + " kg; this shipment weighs " + weightKg + " kg");
    }
}
