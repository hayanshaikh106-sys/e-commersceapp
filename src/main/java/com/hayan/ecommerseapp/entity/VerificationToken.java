package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "verification_tokens")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class VerificationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(nullable = false)
            private Long userId; //Which user this token belong to

    @Column(nullable = false)
    private LocalDateTime expiryDate; // when this token stops being valid

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TokenType type; // EMAIL_VERIFICATION or PASSWORD_RESET
}
