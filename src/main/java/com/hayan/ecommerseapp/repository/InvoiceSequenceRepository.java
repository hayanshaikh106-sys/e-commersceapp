package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.InvoiceSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface InvoiceSequenceRepository extends JpaRepository<InvoiceSequence, Long> {

    // Locks this financial year's counter row until the transaction ends.
    // A second invoice being created at the same time waits here, so numbers can't repeat.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InvoiceSequence> findByFinancialYear(String financialYear);
}