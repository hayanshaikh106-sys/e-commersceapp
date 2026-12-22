package com.hayan.ecommerseapp.dto;

import com.hayan.ecommerseapp.entity.OrderStatus;
import com.hayan.ecommerseapp.entity.PaymentMethod;
import com.hayan.ecommerseapp.entity.PaymentStatus;

// What the customer sees. Deliberately small: no Razorpay ids, no amounts.
public record PaymentStatusResponse(
        Long orderId,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        OrderStatus orderStatus,
        int attempts
) {
}