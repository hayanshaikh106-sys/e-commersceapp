package com.hayan.ecommerseapp.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.MimeMessageHelper;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    // Same bean that powered our TestController earlier

    public void sendVerificationEmail(String toEmail, String token) {
        String link = "http://localhost:8080/api/auth/verify-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Verify your email");
        message.setText("Click the link to verify your email: " + link);

        mailSender.send(message);
    }

    public void sendPasswordResetEmail(String toEmail, String token) {
        String link = "http://localhost:8080/api/auth/reset-password?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Reset your password");
        message.setText("Click the link to reset your password: " + link);

        mailSender.send(message);
    }

    public void sendInvoiceEmail(String toEmail, String invoiceNumber, byte[] pdf) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            // true = multipart, which is what allows attachments
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(toEmail);
            helper.setSubject("Your invoice " + invoiceNumber);
            helper.setText("Thank you for your order. Your invoice " + invoiceNumber + " is attached.");
            helper.addAttachment(invoiceNumber + ".pdf", new ByteArrayResource(pdf), "application/pdf");
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Could not send the invoice email", e);
        }
    }
}
