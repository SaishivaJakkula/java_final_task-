package com.example.shipment.exception;

import org.springframework.http.HttpStatus;

/** The requested resource does not exist (404). */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
