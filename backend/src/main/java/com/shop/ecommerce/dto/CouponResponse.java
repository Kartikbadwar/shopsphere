package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Coupon;
import com.shop.ecommerce.entity.DiscountType;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponResponse(Long id, String code, DiscountType type, BigDecimal value, BigDecimal minOrderAmount,
                             BigDecimal maxDiscount, Integer usageLimit, int usedCount, Instant expiresAt,
                             boolean active, String description) {

    public static CouponResponse from(Coupon c) {
        return new CouponResponse(c.getId(), c.getCode(), c.getDiscountType(), c.getDiscountValue(),
                c.getMinOrderAmount(), c.getMaxDiscount(), c.getUsageLimit(), c.getUsedCount(), c.getExpiresAt(),
                c.isActive(), describe(c));
    }

    public static String describe(Coupon c) {
        String off = c.getDiscountType() == DiscountType.PERCENT
                ? c.getDiscountValue().stripTrailingZeros().toPlainString() + "% off"
                : "Rs " + c.getDiscountValue().stripTrailingZeros().toPlainString() + " off";
        if (c.getMaxDiscount() != null) {
            off += " (up to Rs " + c.getMaxDiscount().stripTrailingZeros().toPlainString() + ")";
        }
        if (c.getMinOrderAmount() != null && c.getMinOrderAmount().signum() > 0) {
            off += " on orders of Rs " + c.getMinOrderAmount().stripTrailingZeros().toPlainString() + "+";
        }
        return off;
    }
}
