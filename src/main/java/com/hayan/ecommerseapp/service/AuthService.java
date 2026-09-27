package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.dto.AuthResponse;
import com.hayan.ecommerseapp.dto.LoginRequest;
import com.hayan.ecommerseapp.dto.RegisterRequest;
import com.hayan.ecommerseapp.entity.Role;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.hayan.ecommerseapp.entity.TokenType;
import com.hayan.ecommerseapp.entity.VerificationToken;
import com.hayan.ecommerseapp.entity.RefreshToken;
import com.hayan.ecommerseapp.repository.RefreshTokenRepository;

import java.time.LocalDateTime;


@Service // Marks this as a Spring-managed business logic class
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final VerificationTokenService verificationTokenService;
    private final EmailService emailService;

    private final RefreshTokenRepository refreshTokenRepository;
    private final CartService cartService;

    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().toLowerCase(); // consistent casing


        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email already registered");
        }

        User user = User.builder()
                .name(request.name())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CUSTOMER)
                .build();

        userRepository.save(user);


        // NEW: generate a verification token and email it
        String token = verificationTokenService.createToken(user.getId(), TokenType.EMAIL_VERIFICATION);
        emailService.sendVerificationEmail(user.getEmail(), token);


        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .token(refreshToken)
                .userId(user.getId())
                .expiryDate(LocalDateTime.now().plusDays(7))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        return new AuthResponse(accessToken, refreshToken);
    }

    public AuthResponse login(LoginRequest request, String guestToken) { // now accepts the guest token too

        String normalizedEmail = request.email().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmail(normalizedEmail).orElseThrow();

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .token(refreshToken)
                .userId(user.getId())
                .expiryDate(LocalDateTime.now().plusDays(7))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        cartService.mergeGuestCartIntoUserCart(user.getId(), guestToken); // merge happens right after successful login

        return new AuthResponse(accessToken, refreshToken);
    }

    public void forgotPassword(String email) {
        String normalizedEmail = email.toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No account found with this email"));

        String token = verificationTokenService.createToken(user.getId(), TokenType.PASSWORD_RESET);
        emailService.sendPasswordResetEmail(user.getEmail(), token);
    }

    public void resetPassword(String token, String newPassword) {
        VerificationToken verificationToken = verificationTokenService.validateToken(token);

        if (verificationToken.getType() != TokenType.PASSWORD_RESET) {
            throw new IllegalArgumentException("Invalid token type");
        }

        User user = userRepository.findById(verificationToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public AuthResponse refreshToken(String refreshTokenValue) {

        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (storedToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new IllegalArgumentException("Refresh token expired, please log in again");
        }

        User user = userRepository.findById(storedToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String newAccessToken = jwtService.generateAccessToken(user);

        return new AuthResponse(newAccessToken, refreshTokenValue);
        // Same refresh token is reused — only the access token is renewed
    }

    public void logout(String refreshTokenValue) {
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        refreshTokenRepository.delete(storedToken);
    }
}