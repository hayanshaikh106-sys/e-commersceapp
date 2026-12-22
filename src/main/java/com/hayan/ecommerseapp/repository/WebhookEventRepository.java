package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    // Quick "have we seen this event already?" check before doing any work.
    boolean existsByRazorpayEventId(String razorpayEventId);
}