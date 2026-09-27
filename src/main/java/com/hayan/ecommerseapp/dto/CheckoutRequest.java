package com.hayan.ecommerseapp.dto;

import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(

        @NotNull(message = "Address ID is required")
        Long addressId
) {}