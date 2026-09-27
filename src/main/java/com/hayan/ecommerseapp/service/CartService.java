package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Cart;
import com.hayan.ecommerseapp.entity.CartItem;
import com.hayan.ecommerseapp.entity.Product;
import com.hayan.ecommerseapp.repository.CartItemRepository;
import com.hayan.ecommerseapp.repository.CartRepository;
import com.hayan.ecommerseapp.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.hayan.ecommerseapp.dto.CartItemResponse;
import com.hayan.ecommerseapp.dto.CartResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.transaction.annotation.Transactional; // new import

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public Cart getOrCreateCart(Long userId, String guestToken) {

        if (userId != null) {
            return cartRepository.findByUserId(userId)
                    .orElseGet(() -> createCart(userId, null));
        }

        if (guestToken != null) {
            return cartRepository.findByGuestToken(guestToken)
                    .orElseGet(() -> createCart(null, guestToken));
        }

        // Neither a logged-in user nor an existing guest token — brand new guest
        return createCart(null, UUID.randomUUID().toString());
    }

    private Cart createCart(Long userId, String guestToken) {
        Cart cart = Cart.builder()
                .userId(userId)
                .guestToken(guestToken)
                .createdAt(LocalDateTime.now())
                .build();
        return cartRepository.save(cart);
    }

    public Cart addItem(Cart cart, Long productId, Integer quantity) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        CartItem existingItem = cartItemRepository.findByCartAndProductId(cart, productId)
                .orElse(null);

        int requestedTotal = quantity + (existingItem != null ? existingItem.getQuantity() : 0);

        if (requestedTotal > product.getStock()) {
            throw new IllegalArgumentException(
                    "Only " + product.getStock() + " units of " + product.getName() + " are available"
            );
        }

        if (existingItem != null) {
            existingItem.setQuantity(requestedTotal);
            cartItemRepository.save(existingItem);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(quantity)
                    .build();
            cartItemRepository.save(newItem);
            cart.getItems().add(newItem); // keep the in-memory cart's items list in sync
        }

        return cart;
    }

    public CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> new CartItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getProduct().getPrice(),
                        item.getQuantity()
                ))
                .toList();

        return new CartResponse(cart.getId(), cart.getGuestToken(), cart.getCreatedAt(), itemResponses);
    }

    public CartResponse updateItemQuantity(Cart cart, Long itemId, Integer quantity) {

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("This item does not belong to your cart");
        }

        if (quantity > item.getProduct().getStock()) {
            throw new IllegalArgumentException(
                    "Only " + item.getProduct().getStock() + " units of " + item.getProduct().getName() + " are available"
            );
        }

        item.setQuantity(quantity);
        cartItemRepository.save(item);

        return toResponse(cartRepository.findById(cart.getId()).orElseThrow());
    }

    public CartResponse removeItem(Cart cart, Long itemId) {

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("This item does not belong to your cart");
        }

        cartItemRepository.delete(item);

        return toResponse(cartRepository.findById(cart.getId()).orElseThrow());
    }



    @Transactional // ensures every step here happens as ONE atomic database transaction, not several
    public void mergeGuestCartIntoUserCart(Long userId, String guestToken) {

        if (guestToken == null) {
            return;
        }

        Cart guestCart = cartRepository.findByGuestToken(guestToken).orElse(null);

        if (guestCart == null) {
            return;
        }

        Cart userCart = cartRepository.findByUserId(userId).orElse(null);

        if (userCart == null) {
            guestCart.setUserId(userId);
            guestCart.setGuestToken(null);
            cartRepository.save(guestCart);
            return;
        }

        // Copy the list before modifying it — avoids ConcurrentModificationException
        List<CartItem> guestItems = new ArrayList<>(guestCart.getItems());

        for (CartItem guestItem : guestItems) {

            CartItem existingItem = cartItemRepository
                    .findByCartAndProductId(userCart, guestItem.getProduct().getId())
                    .orElse(null);

            if (existingItem != null) {
                // Same product already in user's cart — sum quantities
                existingItem.setQuantity(existingItem.getQuantity() + guestItem.getQuantity());
                cartItemRepository.save(existingItem);

                guestCart.getItems().remove(guestItem); // keep guestCart's in-memory list accurate
                cartItemRepository.delete(guestItem);

            } else {
                // Different product — move it over to the user's cart
                guestCart.getItems().remove(guestItem);
                guestItem.setCart(userCart);
                userCart.getItems().add(guestItem); // ALSO add to the new parent's list — this is the missing piece from before
                cartItemRepository.save(guestItem);
            }
        }

        cartItemRepository.flush(); // force every pending item change above to actually hit the database NOW, before we touch guestCart itself

        guestCart.setItems(new ArrayList<>()); // explicitly tell Hibernate: this cart's collection is now empty
        cartRepository.delete(guestCart);
    }

}