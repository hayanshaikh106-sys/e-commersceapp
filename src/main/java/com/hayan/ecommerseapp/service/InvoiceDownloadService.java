package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Order;
import com.hayan.ecommerseapp.entity.PaymentStatus;
import com.hayan.ecommerseapp.exception.ConflictException;
import com.hayan.ecommerseapp.exception.ResourceNotFoundException;
import com.hayan.ecommerseapp.repository.OrderRepository;
import com.hayan.ecommerseapp.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InvoiceDownloadService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;

    // Deliberately NOT @Transactional: each call below runs in its own transaction.
    public byte[] getInvoicePdf(Long userId, Long orderId) {

        // 1. Ownership first. Same 404 for "missing" and "not yours".
        Order order = orderRepository.findById(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        // 2. Only a paid order has an invoice.
        boolean paid = paymentRepository.findByOrderId(order.getId())
                .map(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .orElse(false);
        if (!paid) {
            throw new ConflictException("An invoice is available once the order is paid");
        }

        // 3. Create it if the after-commit listener missed it (a no-op if it already exists).
        invoiceService.createInvoiceIfMissing(orderId);

        // 4. Build the PDF from the stored invoice, in memory.
        return invoicePdfService.generatePdf(orderId);
    }
}