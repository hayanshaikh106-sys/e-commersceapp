package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId); // for order history, newest first

    // LOCKED lookup of one order. The row is held until the transaction ends, so a
    // double-clicked "Pay" can't run create-order twice in parallel for the same order.
    // Same technique as your stock deduction. Only works inside @Transactional.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findWithLockById(Long id);
}