package com.example.shipment.exception;

import org.springframework.http.HttpStatus;

/** The request is valid but breaks a business rule, e.g. the vehicle is too small (422). */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
