package com.hayan.ecommerseapp.exception;

// Thrown when Razorpay can't be reached or rejects our call.
// The cause is kept for server logs; the client only sees our generic message.
public class PaymentGatewayException extends RuntimeException {

    public PaymentGatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}