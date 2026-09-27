package com.hayan.ecommerseapp.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long productId,
        Integer rating,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}