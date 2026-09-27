package com.hayan.ecommerseapp.dto;

import jakarta.validation.constraints.*;

public record ReviewUpdateRequest(

        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        Integer rating,

        @NotBlank(message = "Review text is required")
        String comment
) {}