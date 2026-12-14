package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.ReviewRequest;
import com.shop.ecommerce.dto.ReviewResponse;
import com.shop.ecommerce.dto.ReviewSummary;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.ReviewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Reviews")
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** Public: average rating + all reviews of a product. */
    @GetMapping("/api/products/{id}/reviews")
    public ReviewSummary list(@PathVariable Long id) {
        return reviewService.list(id);
    }

    /** Logged-in users: create or update my review of this product. */
    @PostMapping("/api/products/{id}/reviews")
    public ResponseEntity<ReviewResponse> add(@PathVariable Long id, @AuthenticationPrincipal User user,
                                              @Valid @RequestBody ReviewRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.addOrUpdate(id, user.getId(), req));
    }
}
