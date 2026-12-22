package com.hayan.ecommerseapp.exception;

// Thrown when something doesn't exist OR doesn't belong to the requester.
// Both cases look identical to the client, on purpose (stops id scanning).
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}