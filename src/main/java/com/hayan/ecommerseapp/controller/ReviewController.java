package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.ReviewRequest;
import com.hayan.ecommerseapp.dto.ReviewResponse;
import com.hayan.ecommerseapp.dto.ReviewUpdateRequest;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody ReviewRequest request) {
        Long userId = requireUserId();
        return ResponseEntity.ok(reviewService.createReview(userId, request.productId(), request.rating(), request.comment()));
    }

    @PutMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewUpdateRequest request
    ) {
        Long userId = requireUserId();
        return ResponseEntity.ok(reviewService.updateReview(userId, reviewId, request.rating(), request.comment()));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long reviewId) {
        Long userId = requireUserId();
        reviewService.deleteReview(userId, reviewId);
        return ResponseEntity.noContent().build();
    }

    // Public — no login required to READ reviews, unlike writing them
    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ReviewResponse>> getProductReviews(@PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.getReviewsForProduct(productId));
    }

    @GetMapping("/product/{productId}/average")
    public ResponseEntity<Map<String, Double>> getAverageRating(@PathVariable Long productId) {
        return ResponseEntity.ok(Map.of("averageRating", reviewService.getAverageRating(productId)));
    }

    private Long requireUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        throw new IllegalArgumentException("You must be logged in to do this");
    }
}