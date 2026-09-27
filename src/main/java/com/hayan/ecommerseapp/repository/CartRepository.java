package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUserId(Long userId);
    Optional<Cart> findByGuestToken(String guestToken);
}