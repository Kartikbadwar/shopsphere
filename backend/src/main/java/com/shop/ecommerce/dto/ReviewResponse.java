package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Review;

import java.time.Instant;

public record ReviewResponse(Long id, String userName, int rating, String comment, Instant createdAt) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(r.getId(), r.getUser().getName(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
