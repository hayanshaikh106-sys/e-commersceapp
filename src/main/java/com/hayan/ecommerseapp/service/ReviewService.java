package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.dto.ReviewResponse;
import com.hayan.ecommerseapp.entity.Order;
import com.hayan.ecommerseapp.entity.OrderStatus;
import com.hayan.ecommerseapp.entity.Review;
import com.hayan.ecommerseapp.repository.OrderRepository;
import com.hayan.ecommerseapp.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;

    public ReviewResponse createReview(Long userId, Long productId, Integer rating, String comment) {

        // Verified-purchase check: does this user have a DELIVERED order containing this product?
        boolean hasPurchased = orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(order -> order.getStatus() == OrderStatus.DELIVERED)
                .flatMap(order -> order.getItems().stream())
                .anyMatch(item -> item.getProductId().equals(productId));

        if (!hasPurchased) {
            throw new IllegalArgumentException("You can only review products you have purchased and received");
        }

        // One review per user per product — checked here in code (fast-fail with a clear
        // message) AND enforced again by the database's unique constraint as a backstop
        if (reviewRepository.findByUserIdAndProductId(userId, productId).isPresent()) {
            throw new IllegalArgumentException("You have already reviewed this product");
        }

        Review review = Review.builder()
                .userId(userId)
                .productId(productId)
                .rating(rating)
                .comment(comment)
                .createdAt(LocalDateTime.now())
                .build();

        Review saved = reviewRepository.save(review);
        return toResponse(saved);
    }

    public ReviewResponse updateReview(Long userId, Long reviewId, Integer rating, String comment) {

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));

        // Ownership check — same IDOR-prevention pattern as cart items and addresses
        if (!review.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This review does not belong to you");
        }

        review.setRating(rating);
        review.setComment(comment);
        review.setUpdatedAt(LocalDateTime.now());

        return toResponse(reviewRepository.save(review));
    }

    public void deleteReview(Long userId, Long reviewId) {

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));

        if (!review.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This review does not belong to you");
        }

        reviewRepository.delete(review);
    }

    public List<ReviewResponse> getReviewsForProduct(Long productId) {
        return reviewRepository.findByProductId(productId).stream()
                .map(this::toResponse)
                .toList();
    }

    public Double getAverageRating(Long productId) {
        Double avg = reviewRepository.findAverageRatingByProductId(productId);
        return avg != null ? avg : 0.0; // no reviews yet → 0.0, not null
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(), review.getProductId(), review.getRating(),
                review.getComment(), review.getCreatedAt(), review.getUpdatedAt()
        );
    }
}