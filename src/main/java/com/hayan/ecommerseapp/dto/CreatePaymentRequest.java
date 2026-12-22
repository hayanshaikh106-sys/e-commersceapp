package com.hayan.ecommerseapp.dto;

import jakarta.validation.constraints.NotNull;

// The ONLY thing the client sends. No amount, no user id: both come from the server.
public record CreatePaymentRequest(

        @NotNull(message = "Order id is required")
        Long orderId
) {
}