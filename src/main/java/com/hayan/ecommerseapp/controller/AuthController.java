package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.AuthResponse;
import com.hayan.ecommerseapp.dto.LoginRequest;
import com.hayan.ecommerseapp.dto.RegisterRequest;
import com.hayan.ecommerseapp.service.AuthService;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.entity.VerificationToken;
import com.hayan.ecommerseapp.repository.UserRepository;
import com.hayan.ecommerseapp.service.VerificationTokenService;
import com.hayan.ecommerseapp.dto.ForgotPasswordRequest;
import com.hayan.ecommerseapp.dto.ResetPasswordRequest;
import com.hayan.ecommerseapp.dto.RefreshTokenRequest;
import org.springframework.web.bind.annotation.RequestHeader;


// The actual business logic now lives here — controller just calls into it

import jakarta.validation.Valid;
// Enables the @NotBlank/@Email checks we added on the DTOs to actually run

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController // Marks this as an API endpoint provider — returns JSON, not HTML
@RequestMapping("/api/auth") // Base URL prefix for every endpoint in this class
@RequiredArgsConstructor // Auto-generates constructor for the 'final' field below (dependency injection)
public class AuthController {

    private final AuthService authService;
    private final VerificationTokenService verificationTokenService;
    private final UserRepository userRepository;
    // The ONLY dependency now — controller no longer needs UserRepository,
    // PasswordEncoder, JwtService, or AuthenticationManager directly,
    // since AuthService handles all of that internally

    @PostMapping("/register") // Handles POST requests to /api/auth/register
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        // @Valid triggers validation checks (NotBlank, Email, Size) before this even runs
        // @RequestBody converts incoming JSON into a RegisterRequest object

        return ResponseEntity.ok(authService.register(request));
        // Delegate all the actual work to AuthService, wrap result as 200 OK
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken // same header pattern as cart endpoints
    ) {
        return ResponseEntity.ok(authService.login(request, guestToken));
    }

    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(@RequestParam String token) {
        VerificationToken verificationToken = verificationTokenService.validateToken(token);

        User user = userRepository.findById(verificationToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setEmailVerified(true);
        userRepository.save(user);

        return ResponseEntity.ok("Email verified successfully!");
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.email());
        return ResponseEntity.ok("Password reset link sent to your email");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok("Password reset successfully");
    }
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

}


