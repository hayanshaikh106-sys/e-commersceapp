package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.dto.CreatePaymentResponse;
import com.hayan.ecommerseapp.entity.Order;
import com.hayan.ecommerseapp.entity.OrderStatus;
import com.hayan.ecommerseapp.entity.Payment;
import com.hayan.ecommerseapp.entity.PaymentStatus;
import com.hayan.ecommerseapp.exception.ConflictException;
import com.hayan.ecommerseapp.exception.PaymentGatewayException;
import com.hayan.ecommerseapp.exception.ResourceNotFoundException;
import com.hayan.ecommerseapp.repository.OrderRepository;
import com.hayan.ecommerseapp.repository.PaymentRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import com.hayan.ecommerseapp.dto.VerifyPaymentRequest;
import com.hayan.ecommerseapp.dto.VerifyPaymentResponse;
import com.hayan.ecommerseapp.entity.PaymentMethod;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import com.hayan.ecommerseapp.entity.WebhookEvent;
import com.hayan.ecommerseapp.repository.WebhookEventRepository;
import org.json.JSONException;
import com.hayan.ecommerseapp.dto.PaymentStatusResponse;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    // Final fields: Lombok puts these in the constructor.
    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final WebhookEventRepository webhookEventRepository;
    private final ApplicationEventPublisher eventPublisher;

    // NOT final, so @RequiredArgsConstructor skips it; Spring fills it from application.properties.
    @Value("${razorpay.key-id}")
    private String keyId;

    // The API secret, used ONLY to recompute signatures. Never logged, never returned.
    @Value("${razorpay.key-secret}")
    private String keySecret;

    // The WEBHOOK secret: a different secret from the API key secret. Never logged.
    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    // @Transactional is REQUIRED: the order-row lock lives only until this method ends.
    @Transactional
    public CreatePaymentResponse createOrder(Long userId, Long orderId) {

        // 1. Lock the order row, then check ownership. Same message for "missing" and
        //    "not yours", so a tampered id in DevTools reveals nothing (404 either way).
        Order order = orderRepository.findWithLockById(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        Payment existing = paymentRepository.findByOrderId(orderId).orElse(null);

        // 2. Already paid? Never create another payment for it.
        if (existing != null && existing.getStatus() == PaymentStatus.SUCCESS) {
            throw new ConflictException("This order is already paid");
        }

        // 3. Only a PLACED order can be paid (not CANCELLED, CONFIRMED, etc.).
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new ConflictException("This order can't be paid in its current state");
        }

        // 4. A payment already exists (double-click, retry after failure): return it,
        //    don't create a second Razorpay order.
        if (existing != null) {
            // ABANDONED is set by the failure-handling step (step 6), which will also decide
            // how to restart it. Nothing sets ABANDONED yet, so this is a placeholder guard.
            if (existing.getStatus() == PaymentStatus.ABANDONED) {
                throw new ConflictException("This payment session has expired. Please contact support.");
            }
            return toResponse(orderId, existing);
        }

        // 5. First time: amount comes from OUR order total, never from the client.
        long amountInPaise = toPaise(order.getTotalAmount());

        JSONObject request = new JSONObject();
        request.put("amount", amountInPaise);
        request.put("currency", "INR");
        request.put("receipt", "order_" + order.getId()); // our reference, visible in the dashboard

        String razorpayOrderId;
        try {
            // Fully qualified: Razorpay's Order class has the same name as OUR Order entity.
            com.razorpay.Order razorpayOrder = razorpayClient.orders.create(request);
            razorpayOrderId = razorpayOrder.get("id");
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed for order {}", orderId, e); // real cause: server log only

            // A BAD_REQUEST means Razorpay refused THIS order (for example the amount is too high).
            // That is not an outage, so we don't say "service unavailable".
            String message = e.getMessage();
            if (message != null && message.startsWith("BAD_REQUEST_ERROR")) {
                throw new ConflictException("This order can't be paid online right now. Please contact support.");
            }
            throw new PaymentGatewayException("Payment service is unavailable. Please try again.", e);
        }

        // 6. Save our record of it.
        Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId(razorpayOrderId)
                .amount(order.getTotalAmount())
                .currency("INR")
                .status(PaymentStatus.INITIATED)
                .build(); // attempts defaults to 0 via @Builder.Default

        paymentRepository.save(payment);

        return toResponse(orderId, payment);
    }

    // @Transactional is REQUIRED: the payment-row lock lives until this method ends.
    @Transactional
    public VerifyPaymentResponse verifyPayment(Long userId, VerifyPaymentRequest request) {

        // 1. Locked lookup by Razorpay order id, plus ownership. A pure COD payment has no
        //    Razorpay order id, so it can never be found (or "verified") here.
        //    Same 404 for "missing" and "not yours".
        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(request.razorpayOrderId())
                .filter(p -> p.getOrder().getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        Order order = payment.getOrder();

        // 2. Recompute the signature ourselves. Only our server and Razorpay know the secret.
        String expected = hmacSha256Hex(
                request.razorpayOrderId() + "|" + request.razorpayPaymentId(), keySecret);

        // MessageDigest.isEqual takes the same time however many characters match,
        // so an attacker can't guess the signature one character at a time.
        boolean signatureOk = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                request.razorpaySignature().getBytes(StandardCharsets.UTF_8));

        if (!signatureOk) {
            // State is NOT changed on a bad signature. Log ids only, never secrets.
            log.warn("Invalid payment signature for razorpay order {}", request.razorpayOrderId());
            throw new IllegalArgumentException("Invalid payment signature");
        }

        // 3. Idempotency: already verified. The same payment returns the same answer,
        //    a different payment id for an already-paid order is refused.
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            if (request.razorpayPaymentId().equals(payment.getRazorpayPaymentId())) {
                return toVerifyResponse(order, payment);
            }
            throw new ConflictException("This order is already paid");
        }
        // Note: FAILED and ABANDONED fall through on purpose. If the customer really paid
        // (signature + captured), the money is ours to honour, whatever our status said.

        // 4. The signature proves the ids belong together; it does not prove the amount.
        //    Ask Razorpay directly (fully qualified name: it clashes with OUR Payment entity).
        com.razorpay.Payment razorpayPayment;
        try {
            razorpayPayment = razorpayClient.payments.fetch(request.razorpayPaymentId());
        } catch (RazorpayException e) {
            log.error("Could not fetch razorpay payment for order {}", order.getId(), e);
            throw new PaymentGatewayException("Payment service is unavailable. Please try again.", e);
        }

        JSONObject rzp = razorpayPayment.toJson();
        String rzpStatus = rzp.optString("status");
        String rzpOrderId = rzp.optString("order_id");
        String rzpCurrency = rzp.optString("currency");
        long rzpAmount = rzp.optLong("amount", -1);
        long expectedAmount = toPaise(payment.getAmount()); // OUR amount, from our database

        if (!payment.getRazorpayOrderId().equals(rzpOrderId)
                || !payment.getCurrency().equals(rzpCurrency)
                || rzpAmount != expectedAmount) {
            log.error("Payment mismatch for order {}: expected {} {} on {}, razorpay says {} {} on {}",
                    order.getId(), expectedAmount, payment.getCurrency(), payment.getRazorpayOrderId(),
                    rzpAmount, rzpCurrency, rzpOrderId);
            throw new ConflictException("Payment could not be verified. Please contact support.");
        }

        // Razorpay: deliver goods only once the payment is CAPTURED.
        if (!"captured".equals(rzpStatus)) {
            log.warn("Razorpay payment for order {} has status '{}', not captured yet", order.getId(), rzpStatus);
            throw new ConflictException("Payment is not completed yet. Please try again shortly.");
        }

        // 5. All checks passed: record the payment and confirm the order (shared with the webhook).
        applySuccess(payment, order, request.razorpayPaymentId());

        return toVerifyResponse(order, payment);
    }

    // @Transactional: the payment-row lock and the WebhookEvent insert commit or roll back together.
    @Transactional
    public void handleWebhook(byte[] rawBody, String signature, String eventId) {

        // 1. Signature on the RAW bytes, before anything is parsed.
        if (signature == null || signature.isBlank() || eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Invalid webhook request");
        }
        String expected = hmacSha256Hex(rawBody, webhookSecret);
        boolean signatureOk = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
        if (!signatureOk) {
            log.warn("Webhook with an invalid signature rejected");
            throw new IllegalArgumentException("Invalid webhook signature");
        }

        // 2. Only now is the body trusted enough to parse.
        String eventType;
        JSONObject entity;
        try {
            JSONObject root = new JSONObject(new String(rawBody, StandardCharsets.UTF_8));
            eventType = root.optString("event");
            if (!"payment.captured".equals(eventType) && !"payment.failed".equals(eventType)) {
                log.info("Ignoring webhook event type '{}'", eventType);
                return; // 200 OK: we just don't care about this event
            }
            entity = root.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
        } catch (JSONException e) {
            throw new IllegalArgumentException("Malformed webhook payload");
        }

        String rzpPaymentId = entity.optString("id");
        String rzpOrderId = entity.optString("order_id");

        // 3. Locked lookup. Unknown Razorpay order: answer 200 so Razorpay stops retrying.
        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(rzpOrderId).orElse(null);
        if (payment == null) {
            log.warn("Webhook for unknown razorpay order {}", rzpOrderId);
            return;
        }
        Order order = payment.getOrder();

        // 4. Duplicate delivery? Checked AFTER taking the lock, so two identical events
        //    arriving together are processed one after the other, never in parallel.
        if (webhookEventRepository.existsByRazorpayEventId(eventId)) {
            return;
        }

        // 5. Act on the event.
        if ("payment.captured".equals(eventType)) {
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                if (!rzpPaymentId.equals(payment.getRazorpayPaymentId())) {
                    // A SECOND payment was captured for an order that is already paid.
                    log.error("Order {} already paid, but razorpay payment {} was also captured: needs a manual refund",
                            order.getId(), rzpPaymentId);
                }
                // else: verify already handled this exact payment. Nothing to do.
            } else {
                long expectedAmount = toPaise(payment.getAmount()); // OUR amount
                long rzpAmount = entity.optLong("amount", -1);
                String rzpCurrency = entity.optString("currency");
                String rzpStatus = entity.optString("status");

                if (rzpAmount != expectedAmount
                        || !payment.getCurrency().equals(rzpCurrency)
                        || !"captured".equals(rzpStatus)) {
                    log.error("Webhook mismatch for order {}: expected {} {}, got {} {} (status {})",
                            order.getId(), expectedAmount, payment.getCurrency(), rzpAmount, rzpCurrency, rzpStatus);
                } else {
                    applySuccess(payment, order, rzpPaymentId);
                }
            }
        } else { // payment.failed
            if (payment.getStatus() != PaymentStatus.SUCCESS) { // a failed attempt after a success is normal: ignore
                String reason = entity.optString("error_description");
                if (reason.length() > 250) {
                    reason = reason.substring(0, 250); // column is 255 characters
                }
                payment.setStatus(PaymentStatus.FAILED);
                payment.setAttempts(payment.getAttempts() + 1);
                payment.setFailureReason(reason);
                paymentRepository.save(payment);
            }
        }

        // 6. Remember this event id so a duplicate is ignored. Same transaction as the changes above.
        webhookEventRepository.save(WebhookEvent.builder()
                .razorpayEventId(eventId)
                .eventType(eventType)
                .build());
    }

    // @Transactional: the order lock and the payment lock live until this method ends.
    @Transactional
    public PaymentStatusResponse getPaymentStatus(Long userId, Long orderId) {

        // 1. Lock the order and check ownership. Same 404 for "missing" and "not yours".
        Order order = orderRepository.findWithLockById(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment has been started for this order"));

        // 2. Not paid yet, and an online payment: ask Razorpay what really happened.
        //    This catches a customer who paid while both verify and the webhook were missed.
        if (payment.getStatus() != PaymentStatus.SUCCESS && payment.getRazorpayOrderId() != null) {
            // Take the payment-row lock (the same lock verify and the webhook use), so we
            // can't confirm the same payment twice at the same moment.
            payment = paymentRepository.findByRazorpayOrderIdForUpdate(payment.getRazorpayOrderId())
                    .orElse(payment);
            if (payment.getStatus() != PaymentStatus.SUCCESS) { // re-check: it may have changed while we waited
                reconcileWithRazorpay(payment, order);
            }
        }

        return new PaymentStatusResponse(orderId, payment.getPaymentMethod(),
                payment.getStatus(), order.getStatus(), payment.getAttempts());
    }

    // Rupees (BigDecimal) -> paise (long), EXACTLY. 499.00 -> 49900.
    private long toPaise(BigDecimal rupees) {
        long paise;
        try {
            // movePointRight(2) multiplies by 100 without rounding.
            // longValueExact() THROWS if anything is left after the point (e.g. 499.005),
            // instead of silently rounding money.
            paise = rupees.movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalStateException("Order total has more than 2 decimal places: " + rupees);
        }
        if (paise < 100) { // Razorpay's minimum is 100 paise (Rs 1)
            throw new IllegalStateException("Order total is below the minimum payable amount");
        }
        return paise;
    }

    // Looks through ALL payment attempts Razorpay has for this order. If one is captured
    // for the right amount, we record it, exactly as verify and the webhook would.
    private void reconcileWithRazorpay(Payment payment, Order order) {
        List<com.razorpay.Payment> attempts; // fully qualified: clashes with OUR Payment entity
        try {
            attempts = razorpayClient.orders.fetchPayments(payment.getRazorpayOrderId());
        } catch (RazorpayException e) {
            log.error("Could not reconcile order {} with Razorpay", order.getId(), e);
            throw new PaymentGatewayException("Payment service is unavailable. Please try again.", e);
        }

        long expectedAmount = toPaise(payment.getAmount()); // OUR amount, from our database

        // DSA moment: a LINEAR SEARCH with an early exit. We stop at the first attempt that
        // is captured with the right amount and currency; the rest are never looked at.
        for (com.razorpay.Payment attempt : attempts) {
            JSONObject rzp = attempt.toJson();
            if ("captured".equals(rzp.optString("status"))
                    && rzp.optLong("amount", -1) == expectedAmount
                    && payment.getCurrency().equals(rzp.optString("currency"))) {
                applySuccess(payment, order, rzp.optString("id"));
                return;
            }
        }
        // No captured attempt found: the payment stays as it was.
    }

    private CreatePaymentResponse toResponse(Long orderId, Payment payment) {
        return new CreatePaymentResponse(
                orderId,
                payment.getRazorpayOrderId(),
                toPaise(payment.getAmount()),
                payment.getCurrency(),
                keyId
        );
    }

    // Used by verify: the data is a short String.
    private String hmacSha256Hex(String data, String secret) {
        return hmacSha256Hex(data.getBytes(StandardCharsets.UTF_8), secret);
    }

    // Used by the webhook: the data is the raw request body, byte for byte.
    private String hmacSha256Hex(byte[] data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not compute HMAC", e);
        }
    }

    private VerifyPaymentResponse toVerifyResponse(Order order, Payment payment) {
        return new VerifyPaymentResponse(order.getId(), payment.getStatus(), order.getStatus());
    }

    // The ONE place where a payment becomes SUCCESS. The caller must be inside a
    // @Transactional method that already holds the payment-row lock.
    private void applySuccess(Payment payment, Order order, String razorpayPaymentId) {
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaymentMethod(PaymentMethod.ONLINE); // a COD order paid online becomes ONLINE
        paymentRepository.save(payment);

        if (order.getStatus() == OrderStatus.PLACED) {
            order.setStatus(OrderStatus.CONFIRMED);
            orderRepository.save(order);
        } else if (order.getStatus() == OrderStatus.CANCELLED) {
            // Paid, but the order was cancelled meanwhile. Refunds are deferred, so flag it loudly.
            log.error("Order {} is CANCELLED but payment succeeded: needs a manual refund", order.getId());
        }

        // Tell the rest of the app "this order is paid". The listener only reacts AFTER commit.
        eventPublisher.publishEvent(new PaymentSucceededEvent(order.getId()));
    }

}