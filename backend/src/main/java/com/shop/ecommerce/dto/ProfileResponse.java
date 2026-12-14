package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;

import java.time.Instant;

public record ProfileResponse(Long id, String name, String email, Role role, Instant createdAt) {
    public static ProfileResponse from(User u) {
        return new ProfileResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getCreatedAt());
    }
}
