package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.entity.Payment;
import com.shop.ecommerce.entity.PaymentStatus;

import java.math.BigDecimal;

public record PaymentResponse(Long paymentId, Long orderId, PaymentStatus status, String transactionId,
                              BigDecimal amount, OrderStatus orderStatus) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrder().getId(), p.getStatus(), p.getTransactionId(),
                p.getAmount(), p.getOrder().getStatus());
    }
}
