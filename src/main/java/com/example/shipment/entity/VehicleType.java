package com.example.shipment.entity;

/** Each type knows how to build its own vehicle, so callers never need a switch statement. */
public enum VehicleType {
    TRUCK {
        @Override
        public Vehicle create(String registrationNumber) {
            return new Truck(registrationNumber);
        }
    },
    VAN {
        @Override
        public Vehicle create(String registrationNumber) {
            return new Van(registrationNumber);
        }
    },
    BIKE {
        @Override
        public Vehicle create(String registrationNumber) {
            return new Bike(registrationNumber);
        }
    };

    public abstract Vehicle create(String registrationNumber);
}
