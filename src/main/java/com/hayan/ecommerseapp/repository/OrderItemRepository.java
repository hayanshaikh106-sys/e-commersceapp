package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    // save() and findById() from JpaRepository cover what's needed for now
}