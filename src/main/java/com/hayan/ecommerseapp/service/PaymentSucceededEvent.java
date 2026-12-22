package com.hayan.ecommerseapp.service;

// A small message: "this order's payment just succeeded".
public record PaymentSucceededEvent(Long orderId) {
}