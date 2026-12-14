package com.shop.ecommerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_order_user", columnList = "user_id"),
        @Index(name = "idx_order_status_deadline", columnList = "status, paymentDeadline")
})
@Getter @Setter @NoArgsConstructor
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant paymentDeadline;

    // shipping address snapshot (nullable so orders created before this feature still load)
    @Column(length = 100) private String shippingName;
    @Column(length = 20)  private String shippingPhone;
    @Column(length = 300) private String shippingAddress;
    @Column(length = 100) private String shippingCity;
    @Column(length = 100) private String shippingState;
    @Column(length = 10)  private String shippingPincode;

    /** Coupon used on this order (null if none) and the rupees it took off. totalAmount is already after the discount. */
    @Column(length = 30) private String couponCode;
    @Column(precision = 14, scale = 2) private BigDecimal discountAmount;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();
}
