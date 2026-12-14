package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CouponQuote;
import com.shop.ecommerce.dto.CouponRequest;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.CouponRepository;
import com.shop.ecommerce.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock CouponRepository couponRepository;
    @Mock OrderRepository orderRepository;
    @Mock CartRepository cartRepository;
    @InjectMocks CouponService couponService;

    private Coupon percent(String value, String min, String max) {
        Coupon c = new Coupon();
        c.setId(1L);
        c.setCode("SAVE10");
        c.setDiscountType(DiscountType.PERCENT);
        c.setDiscountValue(new BigDecimal(value));
        c.setMinOrderAmount(new BigDecimal(min));
        c.setMaxDiscount(max == null ? null : new BigDecimal(max));
        return c;
    }

    private Coupon flat(String value, String min) {
        Coupon c = percent("1", min, null);
        c.setCode("FLAT");
        c.setDiscountType(DiscountType.FLAT);
        c.setDiscountValue(new BigDecimal(value));
        return c;
    }

    // ---- discount maths ----

    @Test
    void percentDiscountRespectsTheCap() {
        assertEquals(0, new BigDecimal("500.00").compareTo(
                couponService.discountFor(percent("10", "0", "500"), new BigDecimal("20000"))));
    }

    @Test
    void flatDiscountIsSubtracted() {
        assertEquals(0, new BigDecimal("200.00").compareTo(
                couponService.discountFor(flat("200", "0"), new BigDecimal("2500"))));
    }

    @Test
    void customerAlwaysPaysAtLeastOneRupee() {
        BigDecimal d = couponService.discountFor(flat("500", "0"), new BigDecimal("300"));
        assertEquals(0, new BigDecimal("299.00").compareTo(d));
    }

    // ---- validation rules ----

    @Test
    void unknownCodeIsRejected() {
        when(couponRepository.findByCodeIgnoreCase("NOPE")).thenReturn(Optional.empty());
        assertThrows(BadRequestException.class, () -> couponService.validate(1L, "nope", new BigDecimal("600")));
    }

    @Test
    void belowMinimumOrderIsRejected() {
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(percent("10", "500", null)));
        assertThrows(BadRequestException.class, () -> couponService.validate(1L, "SAVE10", new BigDecimal("499")));
    }

    @Test
    void sameUserCannotUseACouponTwice() {
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(percent("10", "0", null)));
        when(orderRepository.existsByUserIdAndCouponCodeAndStatusNot(1L, "SAVE10", OrderStatus.CANCELLED)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> couponService.validate(1L, "SAVE10", new BigDecimal("600")));
    }

    // ---- quote from the cart ----

    // ---- admin ----

    @Test
    void createRejectsDuplicateCode() {
        when(couponRepository.existsByCodeIgnoreCase("DIWALI")).thenReturn(true);
        assertThrows(ConflictException.class, () ->
                couponService.create(new CouponRequest("DIWALI", DiscountType.FLAT, new BigDecimal("100"), null, null, null, null)));
    }

}
