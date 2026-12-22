package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One payment per order. unique = true makes the DATABASE reject a second row
    // for the same order, even if two requests race. This is the idempotency guard.
    // One-way link only: Order does NOT point back, so no Jackson recursion.
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    // Razorpay's id for the order we create (looks like "order_XXXX").
    // Unique so a webhook can find exactly one Payment by this value.
    @Column(name = "razorpay_order_id", unique = true)
    private String razorpayOrderId;

    // ONLINE by default. COD can switch to ONLINE until the payment is SUCCESS.
    // columnDefinition gives the DATABASE a default too, so existing rows get ONLINE.
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, columnDefinition = "varchar(10) not null default 'ONLINE'")
    @Builder.Default
    private PaymentMethod paymentMethod = PaymentMethod.ONLINE;

    // Filled in only when a payment succeeds. Null until then.
    // Unique so the same successful payment can never be recorded twice.
    @Column(name = "razorpay_payment_id", unique = true)
    private String razorpayPaymentId;

    // Amount in RUPEES, copied from Order.totalAmount (never from the client).
    // We convert to paise only when talking to Razorpay.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    // STRING stores "SUCCESS", not 1: safe if we ever reorder the enum.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.INITIATED;

    // Incremented on each failed attempt. Used later for the failure handling step.
    @Column(nullable = false)
    @Builder.Default
    private int attempts = 0;

    // Razorpay's error text for the last failed attempt (for support/debugging).
    @Column(name = "failure_reason")
    private String failureReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}