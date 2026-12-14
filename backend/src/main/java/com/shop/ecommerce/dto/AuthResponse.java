package com.shop.ecommerce.dto;

public record AuthResponse(String accessToken, String refreshToken, String tokenType,
                           long expiresInMs, String email, String role) {
}
