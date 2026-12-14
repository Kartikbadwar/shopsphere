package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.DiscountType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponRequest(
        @NotBlank @Size(max = 30) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "use letters, numbers, - or _ only") String code,
        @NotNull DiscountType type,
        @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0") BigDecimal value,
        @DecimalMin(value = "0", message = "cannot be negative") BigDecimal minOrderAmount,
        @DecimalMin(value = "0.01", message = "must be greater than 0") BigDecimal maxDiscount,
        @Min(value = 1, message = "must be at least 1") Integer usageLimit,
        Instant expiresAt) {
}
