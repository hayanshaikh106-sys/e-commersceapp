package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Cart;
import com.hayan.ecommerseapp.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    Optional<CartItem> findByCartAndProductId(Cart cart, Long productId);
}