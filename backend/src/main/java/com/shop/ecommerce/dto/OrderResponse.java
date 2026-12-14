package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.CustomerOrder;
import com.shop.ecommerce.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, OrderStatus status, BigDecimal totalAmount, BigDecimal discountAmount,
                            String couponCode, Instant createdAt, Instant paymentDeadline, String customerEmail, Shipping shipping, List<Item> items) {

    public record Item(Long productId, String productName, BigDecimal unitPrice, int quantity, String imageUrl) {
    }

    public record Shipping(String fullName, String phone, String addressLine, String city, String state,
                           String pincode) {
    }

    public static OrderResponse from(CustomerOrder o) {
        Shipping shipping = o.getShippingName() == null ? null
                : new Shipping(o.getShippingName(), o.getShippingPhone(), o.getShippingAddress(),
                o.getShippingCity(), o.getShippingState(), o.getShippingPincode());
        return new OrderResponse(o.getId(), o.getStatus(), o.getTotalAmount(), o.getDiscountAmount(), o.getCouponCode(),
                o.getCreatedAt(), o.getPaymentDeadline(), o.getUser().getEmail(), shipping,
                o.getItems().stream()
                        .map(i -> new Item(i.getProduct().getId(), i.getProductName(), i.getUnitPrice(),
                                i.getQuantity(), i.getProduct().getImageUrl()))
                        .toList());
    }
}
