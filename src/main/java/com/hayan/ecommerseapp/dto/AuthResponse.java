package com.hayan.ecommerseapp.dto;

// What we send back after successful register/login — just the token
public record AuthResponse(String accessToken, String refreshToken) {}