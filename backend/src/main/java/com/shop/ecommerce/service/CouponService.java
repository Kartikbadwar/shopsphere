package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CouponQuote;
import com.shop.ecommerce.dto.CouponRequest;
import com.shop.ecommerce.dto.CouponResponse;
import com.shop.ecommerce.entity.Cart;
import com.shop.ecommerce.entity.CartItem;
import com.shop.ecommerce.entity.Coupon;
import com.shop.ecommerce.entity.DiscountType;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.CouponRepository;
import com.shop.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;

    /** Returns the coupon if this user may use it on this subtotal, otherwise throws with a friendly reason. */
    public Coupon validate(Long userId, String rawCode, BigDecimal subtotal) {
        String code = rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
        Coupon c = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new BadRequestException("Invalid coupon code"));
        if (!c.isActive()) {
            throw new BadRequestException("This coupon is no longer active");
        }
        if (c.getExpiresAt() != null && c.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This coupon has expired");
        }
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) {
            throw new BadRequestException("This coupon has been fully redeemed");
        }
        if (subtotal.compareTo(c.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Add items worth Rs " + c.getMinOrderAmount().stripTrailingZeros().toPlainString()
                    + " or more to use " + c.getCode());
        }
        if (orderRepository.existsByUserIdAndCouponCodeAndStatusNot(userId, c.getCode(), OrderStatus.CANCELLED)) {
            throw new BadRequestException("You have already used this coupon");
        }
        return c;
    }

    /** Discount amount for a subtotal. Never more than the cap, and the customer always pays at least Rs 1. */
    public BigDecimal discountFor(Coupon c, BigDecimal subtotal) {
        BigDecimal discount = c.getDiscountType() == DiscountType.PERCENT
                ? subtotal.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : c.getDiscountValue();
        if (c.getMaxDiscount() != null && discount.compareTo(c.getMaxDiscount()) > 0) {
            discount = c.getMaxDiscount();
        }
        BigDecimal ceiling = subtotal.subtract(BigDecimal.ONE).max(BigDecimal.ZERO);
        return discount.min(ceiling).setScale(2, RoundingMode.HALF_UP);
    }

    /** Atomically uses up one redemption. false = somebody else just took the last one. */
    @Transactional
    public boolean consume(Long couponId) {
        return couponRepository.consume(couponId) > 0;
    }

    @Transactional
    public void release(String code) {
        couponRepository.release(code);
    }

    /** Preview for the checkout page: what would my current cart cost with this code? */
    @Transactional(readOnly = true)
    public CouponQuote quote(Long userId, String code) {
        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            subtotal = subtotal.add(ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }
        Coupon c = validate(userId, code, subtotal);
        BigDecimal discount = discountFor(c, subtotal);
        return new CouponQuote(c.getCode(), CouponResponse.describe(c), subtotal, discount, subtotal.subtract(discount));
    }

    // ---------------- admin ----------------

    @Transactional(readOnly = true)
    public List<CouponResponse> list() {
        return couponRepository.findAllByOrderByCreatedAtDesc().stream().map(CouponResponse::from).toList();
    }

    @Transactional
    public CouponResponse create(CouponRequest req) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Coupon code already exists: " + code);
        }
        if (req.type() == DiscountType.PERCENT && req.value().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("A percentage discount cannot be more than 100");
        }
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDiscountType(req.type());
        c.setDiscountValue(req.value());
        c.setMinOrderAmount(req.minOrderAmount() == null ? BigDecimal.ZERO : req.minOrderAmount());
        c.setMaxDiscount(req.maxDiscount());
        c.setUsageLimit(req.usageLimit());
        c.setExpiresAt(req.expiresAt());
        return CouponResponse.from(couponRepository.save(c));
    }

    @Transactional
    public CouponResponse setActive(Long id, boolean active) {
        Coupon c = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found: " + id));
        c.setActive(active);
        return CouponResponse.from(c);
    }
}
