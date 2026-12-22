package com.hayan.ecommerseapp.dto;

import com.hayan.ecommerseapp.entity.OrderStatus;
import com.hayan.ecommerseapp.entity.PaymentStatus;

// What the browser learns after verification. Deliberately small: no Razorpay ids, no secrets.
public record VerifyPaymentResponse(
        Long orderId,
        PaymentStatus paymentStatus,
        OrderStatus orderStatus
) {
}