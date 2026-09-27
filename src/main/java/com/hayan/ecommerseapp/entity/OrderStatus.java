package com.hayan.ecommerseapp.entity;

public enum OrderStatus {
    PLACED,     // order just created, payment not yet confirmed
    CONFIRMED,  // payment confirmed (relevant once Phase 5 adds real payments)
    SHIPPED,
    DELIVERED,
    CANCELLED
}