package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "invoice_sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One row per Indian financial year, e.g. "2026-27". Unique, so there can't be
    // two counters for the same year.
    @Column(name = "financial_year", nullable = false, unique = true, length = 7)
    private String financialYear;

    // The last number we handed out. The next invoice uses lastNumber + 1.
    @Column(name = "last_number", nullable = false)
    private int lastNumber;
}

