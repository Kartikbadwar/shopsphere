package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CheckoutRequest;
import com.shop.ecommerce.dto.OrderResponse;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.InsufficientStockException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock CartRepository cartRepository;
    @Mock ProductRepository productRepository;
    @Mock UserRepository userRepository;
    @Mock CouponService couponService;
    @InjectMocks OrderService orderService;

    private User user;
    private Product product;
    private Cart cart;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(orderService, "paymentTimeoutMinutes", 5L);
        user = new User();
        user.setId(1L);
        product = new Product();
        product.setId(10L);
        product.setName("Phone");
        product.setPrice(new BigDecimal("50.00"));
        product.setStock(10);
        cart = new Cart();
        cart.setUser(user);
    }

    private CheckoutRequest address() {
        return new CheckoutRequest("Test User", "9876543210", "12 MG Road", "Pune", "Maharashtra", "411001", null);
    }

    private CheckoutRequest addressWithCoupon(String code) {
        return new CheckoutRequest("Test User", "9876543210", "12 MG Road", "Pune", "Maharashtra", "411001", code);
    }

    private void addToCart(int qty) {
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantity(qty);
        cart.getItems().add(item);
    }

    @Test
    void placeOrderFailsWhenStockIsInsufficient() {
        addToCart(50);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(productRepository.decreaseStock(10L, 50)).thenReturn(0);

        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(1L, address()));
        verify(orderRepository, never()).save(any());
    }

    private CustomerOrder pendingOrder(Instant deadline) {
        CustomerOrder o = new CustomerOrder();
        o.setId(5L);
        o.setUser(user);
        o.setStatus(OrderStatus.PENDING_PAYMENT);
        o.setTotalAmount(new BigDecimal("100.00"));
        o.setPaymentDeadline(deadline);
        OrderItem oi = new OrderItem();
        oi.setOrder(o);
        oi.setProduct(product);
        oi.setProductName("Phone");
        oi.setUnitPrice(product.getPrice());
        oi.setQuantity(2);
        o.getItems().add(oi);
        return o;
    }

    @Test
    void cannotCancelAnotherUsersOrder() {
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(pendingOrder(Instant.now().plusSeconds(300))));
        assertThrows(ResourceNotFoundException.class, () -> orderService.cancel(5L, 99L, false));
    }

    @Test
    void cannotCancelConfirmedOrder() {
        CustomerOrder order = pendingOrder(Instant.now().plusSeconds(300));
        order.setStatus(OrderStatus.CONFIRMED);
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        assertThrows(BadRequestException.class, () -> orderService.cancel(5L, 1L, false));
    }

    @Test
    void expiredUnpaidOrderIsCancelledAndRestocked() {
        CustomerOrder order = pendingOrder(Instant.now().minusSeconds(10));
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));

        assertTrue(orderService.expireIfUnpaid(5L));
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(productRepository).increaseStock(10L, 2);
    }

    // ---------------- coupons ----------------

    private Coupon coupon() {
        Coupon c = new Coupon();
        c.setId(3L);
        c.setCode("SAVE10");
        return c;
    }

    @Test
    void cancelGivesTheCouponRedemptionBack() {
        CustomerOrder order = pendingOrder(Instant.now().plusSeconds(300));
        order.setCouponCode("SAVE10");
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));

        orderService.cancel(5L, 1L, false);

        verify(couponService).release("SAVE10");
    }
}
