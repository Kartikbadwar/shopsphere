package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;

public record UserResponse(Long id, String name, String email, Role role, boolean enabled) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.isEnabled());
    }
}
