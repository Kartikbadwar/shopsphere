package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.StatsResponse;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int LOW_STOCK_LIMIT = 10;

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        for (Object[] row : orderRepository.countByStatus()) {
            byStatus.put(((OrderStatus) row[0]).name(), (Long) row[1]);
        }
        // revenue counts only paid orders
        BigDecimal revenue = orderRepository.sumRevenue(
                List.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED));
        List<StatsResponse.LowStock> low = productRepository
                .findTop8ByActiveTrueAndStockLessThanOrderByStockAsc(LOW_STOCK_LIMIT).stream()
                .map((Product p) -> new StatsResponse.LowStock(p.getId(), p.getName(), p.getStock()))
                .toList();
        return new StatsResponse(userRepository.count(), productRepository.countByActiveTrue(),
                orderRepository.count(), revenue == null ? BigDecimal.ZERO : revenue, byStatus, low);
    }
}
