package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.CreatePaymentRequest;
import com.hayan.ecommerseapp.dto.CreatePaymentResponse;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.hayan.ecommerseapp.dto.VerifyPaymentRequest;
import com.hayan.ecommerseapp.dto.VerifyPaymentResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.RequestHeader;
import com.hayan.ecommerseapp.dto.PaymentStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<CreatePaymentResponse> createOrder(@Valid @RequestBody CreatePaymentRequest request) {

        Long userId = getCurrentUserId(); // from the JWT, never from the request body

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to pay");
        }

        return ResponseEntity.ok(paymentService.createOrder(userId, request.orderId()));
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyPaymentResponse> verify(@Valid @RequestBody VerifyPaymentRequest request) {

        Long userId = getCurrentUserId(); // from the JWT, never from the request body

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to pay");
        }

        return ResponseEntity.ok(paymentService.verifyPayment(userId, request));
    }

    @GetMapping("/{orderId}/status")
    public ResponseEntity<PaymentStatusResponse> status(@PathVariable Long orderId) {

        Long userId = getCurrentUserId(); // from the JWT, never from the URL

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to view a payment");
        }

        return ResponseEntity.ok(paymentService.getPaymentStatus(userId, orderId));
    }


    // No @Valid and no DTO: we need the RAW bytes for the signature check.
    // No login needed (Razorpay has no JWT): the signature IS the authentication.
    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {

        try {
            paymentService.handleWebhook(rawBody, signature, eventId);
        } catch (DataIntegrityViolationException e) {
            // Two identical events raced and the unique event id rejected the second.
            // That is exactly what the constraint is for: nothing to do, answer 200.
        }

        return ResponseEntity.ok("ok");
    }

    // Same pattern as OrderController.
    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        return null;
    }
}