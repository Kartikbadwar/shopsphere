package com.shop.ecommerce.scheduler;

import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.service.OrderService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OrderExpirySchedulerTest {
    private final OrderRepository repo = mock(OrderRepository.class);
    private final OrderService orders = mock(OrderService.class);
    private final OrderExpiryScheduler scheduler = new OrderExpiryScheduler(repo, orders);

    @Test
    void expiresEachOrderAndSurvivesFailures() {
        when(repo.findExpiredIds(eq(OrderStatus.PENDING_PAYMENT), any(Instant.class))).thenReturn(List.of(1L, 2L, 3L));
        when(orders.expireIfUnpaid(1L)).thenReturn(true);
        when(orders.expireIfUnpaid(2L)).thenThrow(new RuntimeException("boom"));
        when(orders.expireIfUnpaid(3L)).thenReturn(false);
        scheduler.cancelExpiredOrders();
        verify(orders).expireIfUnpaid(1L);
        verify(orders).expireIfUnpaid(2L);
        verify(orders).expireIfUnpaid(3L);
    }
}
