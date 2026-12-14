package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CheckoutRequest;
import com.shop.ecommerce.dto.OrderPage;
import com.shop.ecommerce.dto.OrderResponse;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.InsufficientStockException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {

    /** Allowed admin transitions. */
    private static final Map<OrderStatus, OrderStatus> NEXT = Map.of(
            OrderStatus.CONFIRMED, OrderStatus.SHIPPED,
            OrderStatus.SHIPPED, OrderStatus.DELIVERED);

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;

    @Value("${app.order.payment-timeout-minutes:5}")
    private long paymentTimeoutMinutes;

    /**
     * Checkout. All stock decrements and the order insert run in ONE transaction:
     * if any item is out of stock the whole thing rolls back, so no partial orders.
     */
    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public OrderResponse placeOrder(Long userId, CheckoutRequest shipping) {
        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new BadRequestException("Cart is empty"));

        CustomerOrder order = new CustomerOrder();
        order.setUser(userRepository.getReferenceById(userId));
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setShippingName(shipping.fullName().trim());
        order.setShippingPhone(shipping.phone().trim());
        order.setShippingAddress(shipping.addressLine().trim());
        order.setShippingCity(shipping.city().trim());
        order.setShippingState(shipping.state().trim());
        order.setShippingPincode(shipping.pincode().trim());
        order.setPaymentDeadline(Instant.now().plus(paymentTimeoutMinutes, ChronoUnit.MINUTES));

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            Product p = ci.getProduct();
            if (productRepository.decreaseStock(p.getId(), ci.getQuantity()) == 0) {
                throw new InsufficientStockException("Insufficient stock for: " + p.getName());
            }
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(p);
            oi.setProductName(p.getName());
            oi.setUnitPrice(p.getPrice());
            oi.setQuantity(ci.getQuantity());
            order.getItems().add(oi);
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }
        if (shipping.couponCode() != null && !shipping.couponCode().isBlank()) {
            Coupon coupon = couponService.validate(userId, shipping.couponCode(), total);
            BigDecimal discount = couponService.discountFor(coupon, total);
            if (!couponService.consume(coupon.getId())) {
                throw new BadRequestException("This coupon has been fully redeemed");
            }
            order.setCouponCode(coupon.getCode());
            order.setDiscountAmount(discount);
            total = total.subtract(discount);
        }
        order.setTotalAmount(total);
        orderRepository.save(order);
        cart.getItems().clear();
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderPage<OrderResponse> myOrders(Long userId, int page, int size) {
        return OrderPage.from(orderRepository.findByUserId(userId, pageable(page, size)), OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderPage<OrderResponse> allOrders(int page, int size) {
        return OrderPage.from(orderRepository.findAll(pageable(page, size)), OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId, Long userId, boolean admin) {
        CustomerOrder o = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        assertVisible(o, userId, admin);
        return OrderResponse.from(o);
    }

    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public OrderResponse cancel(Long orderId, Long userId, boolean admin) {
        CustomerOrder o = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        assertVisible(o, userId, admin);
        if (o.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Only unpaid orders can be cancelled (status: " + o.getStatus() + ")");
        }
        cancelAndRestock(o);
        return OrderResponse.from(o);
    }

    /** Called by the scheduler for orders whose payment window has passed. */
    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public boolean expireIfUnpaid(Long orderId) {
        CustomerOrder o = orderRepository.findByIdForUpdate(orderId).orElse(null);
        if (o == null || o.getStatus() != OrderStatus.PENDING_PAYMENT || o.getPaymentDeadline().isAfter(Instant.now())) {
            return false; // paid or already handled in the meantime
        }
        cancelAndRestock(o);
        return true;
    }

    @Transactional
    public OrderResponse advanceStatus(Long orderId, OrderStatus target) {
        CustomerOrder o = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (NEXT.get(o.getStatus()) != target) {
            throw new BadRequestException("Invalid transition " + o.getStatus() + " -> " + target);
        }
        o.setStatus(target);
        return OrderResponse.from(o);
    }

    private void cancelAndRestock(CustomerOrder o) {
        for (OrderItem i : o.getItems()) {
            productRepository.increaseStock(i.getProduct().getId(), i.getQuantity());
        }
        if (o.getCouponCode() != null) {
            couponService.release(o.getCouponCode()); // give the redemption back
        }
        o.setStatus(OrderStatus.CANCELLED);
    }

    private void assertVisible(CustomerOrder o, Long userId, boolean admin) {
        if (!admin && !o.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found: " + o.getId()); // don't reveal it exists
        }
    }

    private PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
