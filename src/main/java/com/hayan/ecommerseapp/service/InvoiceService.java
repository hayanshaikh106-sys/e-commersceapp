package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Address;
import com.hayan.ecommerseapp.entity.Invoice;
import com.hayan.ecommerseapp.entity.InvoiceSequence;
import com.hayan.ecommerseapp.entity.Order;
import com.hayan.ecommerseapp.exception.ResourceNotFoundException;
import com.hayan.ecommerseapp.repository.InvoiceRepository;
import com.hayan.ecommerseapp.repository.InvoiceSequenceRepository;
import com.hayan.ecommerseapp.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    // The invoice date and the financial year follow Indian time, not the server's clock.
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceSequenceRepository invoiceSequenceRepository;
    private final OrderRepository orderRepository;

    // Seller details come from application.properties, so each client sets their own.
    @Value("${invoice.seller-name}")
    private String sellerName;

    @Value("${invoice.seller-gstin:}") // the ":" gives an empty default if the line is missing
    private String sellerGstin;

    @Value("${invoice.seller-address}")
    private String sellerAddress;

    @Value("${invoice.gst-rate}")
    private BigDecimal gstRate;

    // REQUIRES_NEW = always its OWN transaction. Needed because it runs after the payment
    // transaction has already committed, and must never be able to undo it.
    // Safe to call twice: the second call just returns the invoice that exists.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Invoice createInvoiceIfMissing(Long orderId) {
        return invoiceRepository.findByOrderId(orderId)
                .orElseGet(() -> createInvoice(orderId));
    }

    private Invoice createInvoice(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        LocalDate today = LocalDate.now(INDIA);
        String financialYear = financialYearOf(today);

        // Lock this year's counter row (PESSIMISTIC_WRITE): a second invoice being created
        // at the same moment waits here, so two invoices can never get the same number.
        InvoiceSequence sequence = invoiceSequenceRepository.findByFinancialYear(financialYear)
                .orElseGet(() -> invoiceSequenceRepository.save(
                        InvoiceSequence.builder().financialYear(financialYear).lastNumber(0).build()));

        int number = sequence.getLastNumber() + 1;
        sequence.setLastNumber(number);
        invoiceSequenceRepository.save(sequence);

        // Prices are GST-INCLUSIVE: taxable = total / (1 + rate), and GST = total - taxable,
        // so the two parts always add back to exactly what the customer paid.
        BigDecimal total = order.getTotalAmount();
        BigDecimal divisor = BigDecimal.ONE.add(gstRate.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        BigDecimal taxable = total.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal gst = total.subtract(taxable);

        Address address = order.getAddress(); // the address snapshot chosen at checkout

        Invoice invoice = Invoice.builder()
                .order(order)
                .invoiceNumber(String.format("INV-%s-%04d", financialYear, number))
                .financialYear(financialYear)
                .sequenceNumber(number)
                .invoiceDate(today)
                .gstRate(gstRate)
                .taxableAmount(taxable)
                .gstAmount(gst)
                .totalAmount(total)
                .sellerName(sellerName)
                .sellerGstin(sellerGstin.isBlank() ? null : sellerGstin)
                .sellerAddress(sellerAddress)
                .buyerName(address.getFullName())
                .billingAddress(address.getStreet() + ", " + address.getCity() + ", "
                        + address.getState() + " " + address.getPostalCode() + ", " + address.getCountry())
                .build();

        return invoiceRepository.save(invoice);
    }

    // Indian financial year runs April to March: 15 Dec 2026 -> "2026-27", 10 Feb 2027 -> "2026-27".
    private String financialYearOf(LocalDate date) {
        int startYear = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return String.format("%d-%02d", startYear, (startYear + 1) % 100);
    }
}
