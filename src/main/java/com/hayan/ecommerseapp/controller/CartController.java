package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.AddToCartRequest;
import com.hayan.ecommerseapp.entity.Cart;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.CartService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.hayan.ecommerseapp.dto.CartResponse;
import com.hayan.ecommerseapp.dto.UpdateCartItemRequest;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @Valid @RequestBody AddToCartRequest request,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken,
            HttpServletResponse response
    ) {
        Long userId = getCurrentUserId();

        Cart cart = cartService.getOrCreateCart(userId, guestToken);

        if (userId == null) {
            response.setHeader("X-Guest-Token", cart.getGuestToken());
        }

        Cart updatedCart = cartService.addItem(cart, request.productId(), request.quantity());
        return ResponseEntity.ok(cartService.toResponse(updatedCart));
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        return null; // no logged-in user — guest request
    }

    @GetMapping
    public ResponseEntity<CartResponse> viewCart(
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken,
            HttpServletResponse response
    ) {
        Long userId = getCurrentUserId();

        Cart cart = cartService.getOrCreateCart(userId, guestToken);

        if (userId == null) {
            response.setHeader("X-Guest-Token", cart.getGuestToken());
        }

        return ResponseEntity.ok(cartService.toResponse(cart));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken
    ) {
        Long userId = getCurrentUserId();
        Cart cart = cartService.getOrCreateCart(userId, guestToken);
        return ResponseEntity.ok(cartService.updateItemQuantity(cart, itemId, request.quantity()));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeItem(
            @PathVariable Long itemId,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken
    ) {
        Long userId = getCurrentUserId();
        Cart cart = cartService.getOrCreateCart(userId, guestToken);
        return ResponseEntity.ok(cartService.removeItem(cart, itemId));
    }


}