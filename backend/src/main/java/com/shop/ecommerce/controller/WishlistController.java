package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.WishlistService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Wishlist")
@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public List<ProductResponse> list(@AuthenticationPrincipal User user) {
        return wishlistService.list(user.getId());
    }

    @PutMapping("/{productId}")
    public ResponseEntity<Void> add(@PathVariable Long productId, @AuthenticationPrincipal User user) {
        wishlistService.add(user.getId(), productId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> remove(@PathVariable Long productId, @AuthenticationPrincipal User user) {
        wishlistService.remove(user.getId(), productId);
        return ResponseEntity.noContent().build();
    }
}
