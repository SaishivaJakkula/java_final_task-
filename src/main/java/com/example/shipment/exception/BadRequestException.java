package com.example.shipment.exception;

import org.springframework.http.HttpStatus;

/** The request is well-formed JSON but asks for something invalid (400). */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
