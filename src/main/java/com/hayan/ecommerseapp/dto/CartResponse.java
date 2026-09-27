package com.hayan.ecommerseapp.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CartResponse(
        Long id,
        String guestToken,
        LocalDateTime createdAt,
        List<CartItemResponse> items
) {}