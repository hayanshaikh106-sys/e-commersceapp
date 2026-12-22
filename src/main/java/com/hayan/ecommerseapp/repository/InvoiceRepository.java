package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    // Used by GET /api/invoices/{orderId}, and to avoid creating a second invoice.
    Optional<Invoice> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);
}