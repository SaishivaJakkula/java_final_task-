package com.example.shipment.exception;

import org.springframework.http.HttpStatus;

/** The request clashes with the current state, e.g. a duplicate or a disallowed status change (409). */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
