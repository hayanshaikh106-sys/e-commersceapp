package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false)
    private Long productId; // plain reference for lookup/display — NOT a live @ManyToOne to Product

    @Column(nullable = false)
    private String productName; // SNAPSHOT — copied at checkout time, stays accurate even if the product is later renamed

    @Column(nullable = false)
    private BigDecimal price; // SNAPSHOT — the price actually paid, immune to future price changes

    @Column(nullable = false)
    private Integer quantity;
}