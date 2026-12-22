package com.hayan.ecommerseapp.dto;

import jakarta.validation.constraints.NotBlank;

// The three values Razorpay's checkout returns to the browser after payment.
// Deliberately NO amount, status or user id: we never trust those from the client.
public record VerifyPaymentRequest(

        @NotBlank(message = "Razorpay order id is required")
        String razorpayOrderId,

        @NotBlank(message = "Razorpay payment id is required")
        String razorpayPaymentId,

        @NotBlank(message = "Razorpay signature is required")
        String razorpaySignature
) {
}