package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.OrderPage;
import com.shop.ecommerce.dto.OrderResponse;
import com.shop.ecommerce.dto.StatsResponse;
import com.shop.ecommerce.dto.UserResponse;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.service.OrderService;
import com.shop.ecommerce.service.StatsService;
import com.shop.ecommerce.service.UserAdminService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Admin")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;
    private final UserAdminService userAdminService;
    private final StatsService statsService;

    /** Dashboard numbers: users, products, orders, revenue, orders per status, low-stock products. */
    @GetMapping("/stats")
    public StatsResponse stats() {
        return statsService.stats();
    }

    @GetMapping("/orders")
    public OrderPage<OrderResponse> orders(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return orderService.allOrders(page, size);
    }

    /** CONFIRMED -> SHIPPED -> DELIVERED */
    @PatchMapping("/orders/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @RequestParam OrderStatus status) {
        return orderService.advanceStatus(id, status);
    }

    @GetMapping("/users")
    public OrderPage<UserResponse> users(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return userAdminService.list(page, size);
    }

    @PatchMapping("/users/{id}/enabled")
    public UserResponse setEnabled(@PathVariable Long id, @RequestParam boolean value) {
        return userAdminService.setEnabled(id, value);
    }
}
