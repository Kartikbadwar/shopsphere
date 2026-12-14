package com.shop.ecommerce.repository;

import com.shop.ecommerce.entity.CustomerOrder;
import com.shop.ecommerce.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    Page<CustomerOrder> findByUserId(Long userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findByIdForUpdate(@Param("id") Long id);

    boolean existsByUserIdAndCouponCodeAndStatusNot(Long userId, String couponCode, OrderStatus status);

    @Query("select o.status, count(o) from CustomerOrder o group by o.status")
    List<Object[]> countByStatus();

    /** null when there are no matching orders. */
    @Query("select sum(o.totalAmount) from CustomerOrder o where o.status in :statuses")
    BigDecimal sumRevenue(@Param("statuses") Collection<OrderStatus> statuses);

    @Query("select o.id from CustomerOrder o where o.status = :status and o.paymentDeadline < :now")
    List<Long> findExpiredIds(@Param("status") OrderStatus status, @Param("now") Instant now);
}
