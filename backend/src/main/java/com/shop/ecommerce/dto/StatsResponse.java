package com.shop.ecommerce.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Numbers for the admin dashboard. */
public record StatsResponse(long totalUsers, long totalProducts, long totalOrders, BigDecimal revenue,
                            Map<String, Long> ordersByStatus, List<LowStock> lowStock) {

    public record LowStock(Long id, String name, int stock) {
    }
}
