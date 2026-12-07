package com.example.shipment.exception;

/** No sequence of roads connects the two hubs (404 with a clear message). */
public class RouteNotFoundException extends ResourceNotFoundException {

    public RouteNotFoundException(String from, String to) {
        super("No route exists from " + from + " to " + to);
    }
}
