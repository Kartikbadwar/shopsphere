package com.shop.ecommerce.dto;

import java.math.BigDecimal;

/** What the cart total would be with the coupon applied (preview only, nothing is redeemed). */
public record CouponQuote(String code, String description, BigDecimal subtotal, BigDecimal discount, BigDecimal total) {
}
