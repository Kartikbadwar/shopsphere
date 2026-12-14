package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.PageResponse;
import com.shop.ecommerce.dto.ProductRequest;
import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Tag(name = "Products")
@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /** Public: search, filter, sort and paginate. e.g. /api/products?q=phone&categoryId=1&minPrice=100&sortBy=price&direction=asc */
    @GetMapping("/api/products")
    public PageResponse<ProductResponse> search(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) Long categoryId,
                                                @RequestParam(required = false) BigDecimal minPrice,
                                                @RequestParam(required = false) BigDecimal maxPrice,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(defaultValue = "createdAt") String sortBy,
                                                @RequestParam(defaultValue = "desc") String direction) {
        return productService.search(q, categoryId, minPrice, maxPrice, page, size, sortBy, direction);
    }

    @GetMapping("/api/products/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return productService.get(id);
    }

    @PostMapping("/api/products")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest req,
                                                  @AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(req, user.getId()));
    }

    @PutMapping("/api/products/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest req,
                                  @AuthenticationPrincipal User user) {
        return productService.update(id, req, user.getId(), user.getRole() == Role.ADMIN);
    }

    @DeleteMapping("/api/products/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User user) {
        productService.delete(id, user.getId(), user.getRole() == Role.ADMIN);
        return ResponseEntity.noContent().build();
    }

    /** Seller dashboard: only my products. */
    @GetMapping("/api/seller/products")
    public PageResponse<ProductResponse> mine(@AuthenticationPrincipal User user,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return productService.mine(user.getId(), page, size);
    }
}
