package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.PaymentRequest;
import com.shop.ecommerce.dto.PaymentResponse;
import com.shop.ecommerce.entity.CustomerOrder;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.entity.Payment;
import com.shop.ecommerce.entity.PaymentStatus;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    /**
     * Simulated payment. The order row is locked (SELECT ... FOR UPDATE) so a payment cannot race with
     * the expiry job or a second payment, and the idempotency key makes client retries safe.
     */
    @Transactional
    public PaymentResponse pay(Long orderId, Long userId, PaymentRequest req) {
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!order.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }

        Optional<Payment> existing = paymentRepository.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            Payment p = existing.get();
            if (!p.getOrder().getId().equals(orderId)) {
                throw new ConflictException("Idempotency key already used for another order");
            }
            return PaymentResponse.from(p); // retry: return the original result, never charge twice
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Order is not awaiting payment (status: " + order.getStatus() + ")");
        }
        if (order.getPaymentDeadline().isBefore(Instant.now())) {
            throw new BadRequestException("Payment window expired");
        }

        boolean fail = Boolean.TRUE.equals(req.simulateFailure());
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setMethod(req.method());
        payment.setIdempotencyKey(req.idempotencyKey());
        payment.setStatus(fail ? PaymentStatus.FAILED : PaymentStatus.SUCCESS);
        payment.setTransactionId(fail ? null : "TXN-" + UUID.randomUUID());
        if (!fail) {
            order.setStatus(OrderStatus.CONFIRMED);
        }
        return PaymentResponse.from(paymentRepository.save(payment));
    }
}
