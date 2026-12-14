package com.shop.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CouponValidateRequest(@NotBlank @Size(max = 30) String code) {
}
