package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.ReviewRequest;
import com.shop.ecommerce.dto.ReviewResponse;
import com.shop.ecommerce.dto.ReviewSummary;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.Review;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.ReviewRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock ReviewRepository reviewRepository;
    @Mock ProductRepository productRepository;
    @Mock UserRepository userRepository;
    @InjectMocks ReviewService reviewService;

    private Product product;
    private User user;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(10L);
        product.setActive(true);
        user = new User();
        user.setId(7L);
        user.setName("Priya");
    }

    private Review review(int rating, String name) {
        User u = new User();
        u.setName(name);
        Review r = new Review();
        r.setUser(u);
        r.setRating(rating);
        return r;
    }

    @Test
    void postingAgainUpdatesTheExistingReview() {
        Review existing = review(2, "Priya");
        existing.setProduct(product);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(reviewRepository.findByProductIdAndUserId(10L, 7L)).thenReturn(Optional.of(existing));
        when(reviewRepository.save(existing)).thenReturn(existing);

        reviewService.addOrUpdate(10L, 7L, new ReviewRequest(4, "   "));

        assertEquals(4, existing.getRating());
        assertNull(existing.getComment()); // blank comment is stored as null
        verify(userRepository, never()).getReferenceById(any());
    }

    @Test
    void listWithNoReviewsHasZeroAverage() {
        when(reviewRepository.findByProductIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());
        when(reviewRepository.averageRating(10L)).thenReturn(null);

        ReviewSummary s = reviewService.list(10L);

        assertEquals(0.0, s.average());
        assertEquals(0, s.count());
    }
}
