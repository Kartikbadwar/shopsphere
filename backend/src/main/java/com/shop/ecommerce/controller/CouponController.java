package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.CouponService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Coupons")
@RestController
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    /** Customer: preview the discount of a code on my current cart. */
    @PostMapping("/api/coupons/validate")
    public CouponQuote validate(@AuthenticationPrincipal User user, @Valid @RequestBody CouponValidateRequest req) {
        return couponService.quote(user.getId(), req.code());
    }

    @GetMapping("/api/admin/coupons")
    public List<CouponResponse> list() {
        return couponService.list();
    }

    @PostMapping("/api/admin/coupons")
    public ResponseEntity<CouponResponse> create(@Valid @RequestBody CouponRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.create(req));
    }

    @PatchMapping("/api/admin/coupons/{id}/active")
    public CouponResponse setActive(@PathVariable Long id, @RequestParam boolean value) {
        return couponService.setActive(id, value);
    }
}
