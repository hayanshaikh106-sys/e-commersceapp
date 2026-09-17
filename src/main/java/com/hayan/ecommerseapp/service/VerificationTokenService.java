package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.TokenType;
import com.hayan.ecommerseapp.entity.VerificationToken;
import com.hayan.ecommerseapp.repository.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerificationTokenService {

    private final VerificationTokenRepository tokenRepository;

    public String createToken(Long userId, TokenType type) {
        String token = UUID.randomUUID().toString();
        // Generates a random, unique string like "a3f5e8b2-91c4-4d7a-9f21-b8c3e5d7a012"

        LocalDateTime expiry = (type == TokenType.PASSWORD_RESET)
                ? LocalDateTime.now().plusMinutes(15)   // shorter for sensitive action
                : LocalDateTime.now().plusHours(24);    // longer for low-risk verification

        VerificationToken verificationToken = VerificationToken.builder()
                .token(token)
                .userId(userId)
                .expiryDate(expiry)
                .type(type)
                .build();

        tokenRepository.save(verificationToken);
        return token;
    }

    public VerificationToken validateToken(String token) {
        VerificationToken verificationToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));

        if (verificationToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token has expired");
        }

        return verificationToken;
    }
}