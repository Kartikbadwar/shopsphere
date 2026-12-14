package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.OrderService;
import com.shop.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Orders")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    /** Checkout: turns the current cart into an order (with shipping address) and reserves stock. */
    @PostMapping
    public ResponseEntity<OrderResponse> checkout(@AuthenticationPrincipal User user,
                                                  @Valid @RequestBody CheckoutRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(user.getId(), req));
    }

    @GetMapping
    public OrderPage<OrderResponse> myOrders(@AuthenticationPrincipal User user,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return orderService.myOrders(user.getId(), page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return orderService.get(id, user.getId(), user.getRole() == Role.ADMIN);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return orderService.cancel(id, user.getId(), user.getRole() == Role.ADMIN);
    }

    @PostMapping("/{id}/pay")
    public PaymentResponse pay(@PathVariable Long id, @AuthenticationPrincipal User user,
                               @Valid @RequestBody PaymentRequest req) {
        return paymentService.pay(id, user.getId(), req);
    }
}
