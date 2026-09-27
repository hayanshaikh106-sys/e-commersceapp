package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.CheckoutRequest;
import com.hayan.ecommerseapp.dto.OrderResponse;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(@Valid @RequestBody CheckoutRequest request) {

        Long userId = getCurrentUserId();

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to checkout");
        }

        return ResponseEntity.ok(orderService.checkout(userId, request.addressId()));
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        return null;
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getMyOrders() {

        Long userId = getCurrentUserId();

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to view your orders");
        }

        return ResponseEntity.ok(orderService.getMyOrders(userId));
    }
}