package com.ecommerce.service.impl;

import com.ecommerce.dto.request.ReviewRequest;
import com.ecommerce.dto.response.ReviewResponse;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.Review;
import com.ecommerce.entity.User;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.ReviewRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public List<ReviewResponse> getProductReviews(Long tenantId, Long productId) {
        Double avg = reviewRepository.findAverageRatingByProductIdAndTenantId(productId, tenantId);
        long count = reviewRepository.countByProductIdAndTenantId(productId, tenantId);

        return reviewRepository.findByProductIdAndTenantIdOrderByCreatedAtDesc(productId, tenantId)
                .stream().map(r -> {
                    ReviewResponse resp = ReviewResponse.from(r);
                    resp.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
                    resp.setReviewCount(count);
                    return resp;
                }).collect(Collectors.toList());
    }

    @Transactional
    public ReviewResponse addReview(Long tenantId, Long userId, Long productId, ReviewRequest request) {
        if (reviewRepository.existsByProductIdAndUserIdAndTenantId(productId, userId, tenantId)) {
            throw new BusinessException("You have already reviewed this product");
        }
        Product product = productRepository.findById(productId)
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Review review = Review.builder()
                .product(product)
                .user(user)
                .rating(request.getRating().shortValue())
                .comment(request.getComment())
                .tenantId(tenantId)
                .build();

        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public ReviewResponse updateReview(Long tenantId, Long userId, Long reviewId, ReviewRequest request) {
        Review review = reviewRepository.findById(reviewId)
                .filter(r -> r.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Review", reviewId));
        if (!review.getUser().getId().equals(userId)) {
            throw new BusinessException("You can only edit your own reviews");
        }
        review.setRating(request.getRating().shortValue());
        review.setComment(request.getComment());
        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public void deleteReview(Long tenantId, Long userId, Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .filter(r -> r.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Review", reviewId));
        if (!review.getUser().getId().equals(userId)) {
            throw new BusinessException("You can only delete your own reviews");
        }
        reviewRepository.delete(review);
    }
}
