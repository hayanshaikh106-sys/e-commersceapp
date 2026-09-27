package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "productId"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId; // pulled from JWT — never trusted from client input

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private Integer rating; // 1-5 stars

    @Column(length = 1000)
    private String comment; // the review text — nullable is fine if someone wants rating-only, but required per your final spec, enforced via DTO validation

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt; // set on edit, null until first edit
}