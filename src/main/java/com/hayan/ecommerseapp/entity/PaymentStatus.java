package com.hayan.ecommerseapp.entity;

// The lifecycle of a payment. Kept separate from OrderStatus on purpose:
// an order can be PLACED while its payment is still INITIATED or FAILED.
public enum PaymentStatus {
    INITIATED,  // Razorpay order created, customer hasn't paid yet
    SUCCESS,    // payment verified server-side (signature + amount)
    FAILED,     // an attempt failed; the customer can retry on the same Razorpay order
    ABANDONED   // customer never completed it and the Razorpay order expired
}