package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.ReviewRequest;
import com.shop.ecommerce.dto.ReviewResponse;
import com.shop.ecommerce.dto.ReviewSummary;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.Review;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.ReviewRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ReviewSummary list(Long productId) {
        List<ReviewResponse> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream().map(ReviewResponse::from).toList();
        Double avg = reviewRepository.averageRating(productId);
        double rounded = avg == null ? 0 : Math.round(avg * 10) / 10.0;
        return new ReviewSummary(rounded, reviews.size(), reviews);
    }

    /** Creates the user's review for this product, or updates it if they already wrote one. */
    @Transactional
    public ReviewResponse addOrUpdate(Long productId, Long userId, ReviewRequest req) {
        Product product = productRepository.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        Review review = reviewRepository.findByProductIdAndUserId(productId, userId).orElseGet(() -> {
            Review r = new Review();
            r.setProduct(product);
            r.setUser(userRepository.getReferenceById(userId));
            return r;
        });
        review.setRating(req.rating());
        review.setComment(req.comment() == null || req.comment().isBlank() ? null : req.comment().trim());
        return ReviewResponse.from(reviewRepository.save(review));
    }
}
