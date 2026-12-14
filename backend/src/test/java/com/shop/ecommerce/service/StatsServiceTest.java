package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.StatsResponse;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock UserRepository userRepository;
    @Mock ProductRepository productRepository;
    @Mock OrderRepository orderRepository;
    @InjectMocks StatsService statsService;

    @Test
    void collectsCountsRevenueAndLowStock() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{OrderStatus.CONFIRMED, 3L});
        rows.add(new Object[]{OrderStatus.CANCELLED, 1L});
        Product low = new Product();
        low.setId(9L);
        low.setName("Laptop");
        low.setStock(2);

        when(orderRepository.countByStatus()).thenReturn(rows);
        when(orderRepository.sumRevenue(any())).thenReturn(new BigDecimal("12500.00"));
        when(productRepository.findTop8ByActiveTrueAndStockLessThanOrderByStockAsc(anyInt())).thenReturn(List.of(low));
        when(userRepository.count()).thenReturn(5L);
        when(productRepository.countByActiveTrue()).thenReturn(30L);
        when(orderRepository.count()).thenReturn(4L);

        StatsResponse s = statsService.stats();

        assertEquals(5, s.totalUsers());
        assertEquals(30, s.totalProducts());
        assertEquals(4, s.totalOrders());
        assertEquals(0, new BigDecimal("12500.00").compareTo(s.revenue()));
        assertEquals(3L, s.ordersByStatus().get("CONFIRMED"));
        assertEquals(0L, s.ordersByStatus().get("SHIPPED")); // statuses with no orders are still listed
        assertEquals(1, s.lowStock().size());
        assertEquals("Laptop", s.lowStock().get(0).name());
    }

}
