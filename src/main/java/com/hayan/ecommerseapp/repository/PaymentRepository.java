package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // "order.id" in the entity becomes OrderId here. Used by create-order and the status check.
    Optional<Payment> findByOrderId(Long orderId);

    // Normal (unlocked) lookup by Razorpay's order id, for read-only checks.
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    // LOCKED lookup: the row is held until the transaction ends, so /verify and the
    // webhook can't both confirm the same payment at the same moment.
    // Same technique as your stock deduction at checkout.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.razorpayOrderId = :razorpayOrderId")
    Optional<Payment> findByRazorpayOrderIdForUpdate(@Param("razorpayOrderId") String razorpayOrderId);
}