package com.example.shipment.exception;

import org.springframework.http.HttpStatus;

/** Base class for errors the client can act on. The message is safe to show to the caller. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
