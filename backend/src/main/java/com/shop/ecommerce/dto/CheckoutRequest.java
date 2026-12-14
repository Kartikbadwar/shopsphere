package com.shop.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Shipping details collected at checkout. */
public record CheckoutRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{8,15}$", message = "enter a valid phone number") String phone,
        @NotBlank @Size(max = 300) String addressLine,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String state,
        @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "must be a 6-digit pincode") String pincode,
        @Size(max = 30) String couponCode) {
}
