package com.shop.ecommerce.scheduler;

import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** Cancels unpaid orders after the payment window and puts the stock back. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryScheduler {

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${app.order.expiry-check-ms:60000}")
    public void cancelExpiredOrders() {
        List<Long> ids = orderRepository.findExpiredIds(OrderStatus.PENDING_PAYMENT, Instant.now());
        int cancelled = 0;
        for (Long id : ids) {
            try {
                if (orderService.expireIfUnpaid(id)) cancelled++;
            } catch (Exception e) {
                log.error("Failed to expire order {}", id, e);
            }
        }
        if (cancelled > 0) log.info("Auto-cancelled {} unpaid order(s)", cancelled);
    }
}
