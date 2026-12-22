package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Invoice;
import com.hayan.ecommerseapp.repository.OrderRepository;
import com.hayan.ecommerseapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class InvoiceEventListener {

    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;
    private final EmailService emailService;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    // Runs only AFTER the payment transaction has committed. Nothing here can undo the payment.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSucceeded(PaymentSucceededEvent event) {

        Invoice invoice;
        try {
            invoice = invoiceService.createInvoiceIfMissing(event.orderId());
        } catch (Exception e) {
            // The customer has paid. The invoice is created on demand at download time.
            log.error("Invoice for order {} could not be created now", event.orderId(), e);
            return;
        }

        // A separate try: a failed email must not hide the fact that the invoice exists.
        try {
            byte[] pdf = invoicePdfService.generatePdf(event.orderId());
            Long userId = orderRepository.findById(event.orderId()).orElseThrow().getUserId();
            String email = userRepository.findById(userId).orElseThrow().getEmail();
            emailService.sendInvoiceEmail(email, invoice.getInvoiceNumber(), pdf);
        } catch (Exception e) {
            log.error("Invoice {} was created but the email failed", invoice.getInvoiceNumber(), e);
        }
    }
}