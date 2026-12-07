package com.example.shipment.exception;

/** The driver is already on a different active route, so cannot take this one (409). */
public class DriverUnavailableException extends ConflictException {

    public DriverUnavailableException(String driverName) {
        super("Driver " + driverName + " is already on another active route");
    }
}
