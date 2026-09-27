package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId); // for order history, newest first
}