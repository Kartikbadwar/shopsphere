package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Product;

import java.io.Serializable;
import java.math.BigDecimal;

/** Serializable because it is stored in the Redis cache. */
public record ProductResponse(Long id, String name, String description, BigDecimal price, int stock,
                              Long categoryId, String categoryName, Long sellerId,
                              String imageUrl) implements Serializable {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getStock(),
                p.getCategory().getId(), p.getCategory().getName(), p.getSeller().getId(), p.getImageUrl());
    }
}
