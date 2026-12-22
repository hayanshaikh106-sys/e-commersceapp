package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.InvoiceDownloadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceDownloadService invoiceDownloadService;

    @GetMapping("/{orderId}")
    public ResponseEntity<byte[]> download(@PathVariable Long orderId) {

        Long userId = getCurrentUserId(); // from the JWT, never from the URL

        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to download an invoice");
        }

        byte[] pdf = invoiceDownloadService.getInvoicePdf(userId, orderId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-" + orderId + ".pdf\"")
                .body(pdf);
    }

    // Same pattern as the other controllers.
    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        return null;
    }
}