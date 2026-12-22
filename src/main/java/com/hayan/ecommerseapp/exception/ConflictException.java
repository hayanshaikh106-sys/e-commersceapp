package com.hayan.ecommerseapp.exception;

// Thrown when the request is valid but the current state doesn't allow it,
// e.g. paying for an order that is already CONFIRMED or CANCELLED.
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}