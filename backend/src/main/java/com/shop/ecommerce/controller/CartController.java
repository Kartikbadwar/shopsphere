package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.CartItemRequest;
import com.shop.ecommerce.dto.CartQuantityRequest;
import com.shop.ecommerce.dto.CartResponse;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Cart")
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public CartResponse get(@AuthenticationPrincipal User user) {
        return cartService.get(user.getId());
    }

    @PostMapping("/items")
    public CartResponse add(@AuthenticationPrincipal User user, @Valid @RequestBody CartItemRequest req) {
        return cartService.addItem(user.getId(), req);
    }

    @PutMapping("/items/{productId}")
    public CartResponse update(@AuthenticationPrincipal User user, @PathVariable Long productId,
                               @Valid @RequestBody CartQuantityRequest req) {
        return cartService.updateQuantity(user.getId(), productId, req.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse remove(@AuthenticationPrincipal User user, @PathVariable Long productId) {
        return cartService.removeItem(user.getId(), productId);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(@AuthenticationPrincipal User user) {
        cartService.clear(user.getId());
        return ResponseEntity.noContent().build();
    }
}
