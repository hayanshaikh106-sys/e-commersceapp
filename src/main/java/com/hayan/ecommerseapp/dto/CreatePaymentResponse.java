package com.hayan.ecommerseapp.dto;

// What the Razorpay checkout widget needs in Phase 7.
public record CreatePaymentResponse(
        Long orderId,           // our order id
        String razorpayOrderId, // Razorpay's id, e.g. "order_XXXX"
        long amount,            // in PAISE (Rs 499.00 -> 49900), the unit Razorpay uses
        String currency,        // "INR"
        String keyId            // PUBLIC key id (rzp_test_...), safe to send to the browser
) {
}