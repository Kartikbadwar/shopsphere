package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.PaymentRequest;
import com.shop.ecommerce.dto.PaymentResponse;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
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
class PaymentServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock PaymentRepository paymentRepository;
    @InjectMocks PaymentService paymentService;

    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);
        order = new CustomerOrder();
        order.setId(5L);
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setPaymentDeadline(Instant.now().plusSeconds(300));
    }

    @Test
    void successfulPaymentConfirmsOrder() {
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("k1")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponse res = paymentService.pay(5L, 1L, new PaymentRequest("CARD", "k1", false));

        assertEquals(PaymentStatus.SUCCESS, res.status());
        assertNotNull(res.transactionId());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void failedPaymentKeepsOrderPending() {
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("k2")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponse res = paymentService.pay(5L, 1L, new PaymentRequest("CARD", "k2", true));

        assertEquals(PaymentStatus.FAILED, res.status());
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus());
    }

    @Test
    void retryWithSameIdempotencyKeyDoesNotChargeAgain() {
        Payment previous = new Payment();
        previous.setId(77L);
        previous.setOrder(order);
        previous.setAmount(order.getTotalAmount());
        previous.setStatus(PaymentStatus.SUCCESS);
        previous.setTransactionId("TXN-1");
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("k1")).thenReturn(Optional.of(previous));

        PaymentResponse res = paymentService.pay(5L, 1L, new PaymentRequest("CARD", "k1", false));

        assertEquals(77L, res.paymentId());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void idempotencyKeyCannotBeReusedForAnotherOrder() {
        CustomerOrder other = new CustomerOrder();
        other.setId(999L);
        Payment previous = new Payment();
        previous.setOrder(other);
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("k1")).thenReturn(Optional.of(previous));

        assertThrows(ConflictException.class,
                () -> paymentService.pay(5L, 1L, new PaymentRequest("CARD", "k1", false)));
    }

    @Test
    void cannotPayAfterDeadline() {
        order.setPaymentDeadline(Instant.now().minusSeconds(1));
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("k3")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class,
                () -> paymentService.pay(5L, 1L, new PaymentRequest("CARD", "k3", false)));
    }

}
