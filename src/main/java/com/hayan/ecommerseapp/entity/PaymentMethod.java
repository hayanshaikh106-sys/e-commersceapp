package com.hayan.ecommerseapp.entity;

// How the customer pays. Both are tracked in the same Payment row, so one
// order can never end up with two payments.
public enum PaymentMethod {
    ONLINE, // UPI, card, netbanking, wallet: anything Razorpay handles
    COD     // cash on delivery; the customer can still switch to ONLINE until paid
}