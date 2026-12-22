package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "webhook_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Razorpay sends a unique id with every webhook delivery (X-Razorpay-Event-Id header).
    // unique = true means the DATABASE rejects a second insert of the same event,
    // so a duplicate delivery can never be processed twice, even if two arrive at once.
    @Column(name = "razorpay_event_id", nullable = false, unique = true, length = 100)
    private String razorpayEventId;

    // e.g. "payment.captured" or "payment.failed". Useful for debugging only.
    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    // When we first received this event.
    @CreationTimestamp
    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;
}