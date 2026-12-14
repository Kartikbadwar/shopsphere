package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Cart;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<Item> items, BigDecimal total) {

    public record Item(Long productId, String name, BigDecimal price, int quantity, BigDecimal subtotal,
                       String imageUrl, int stock) {
    }

    public static CartResponse from(Cart cart) {
        List<Item> items = cart.getItems().stream()
                .map(i -> new Item(i.getProduct().getId(), i.getProduct().getName(), i.getProduct().getPrice(),
                        i.getQuantity(), i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())),
                        i.getProduct().getImageUrl(), i.getProduct().getStock()))
                .toList();
        BigDecimal total = items.stream().map(Item::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, total);
    }
}
