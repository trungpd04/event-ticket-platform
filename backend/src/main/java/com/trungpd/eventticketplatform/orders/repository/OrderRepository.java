package com.trungpd.eventticketplatform.orders.repository;

import com.trungpd.eventticketplatform.orders.entity.Order;
import com.trungpd.eventticketplatform.orders.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderCode(String orderCode);

    Optional<Order> findByPaymentCode(String paymentCode);

    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    Page<Order> findByCustomerIdAndStatus(Long customerId, OrderStatus status, Pageable pageable);

    @Query("""
            SELECT o FROM Order o
            WHERE o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PENDING_PAYMENT
              AND o.expiredAt IS NOT NULL
              AND o.expiredAt <= CURRENT_TIMESTAMP
            """)
    List<Order> findExpiredPendingOrders();

    @Query("""
            SELECT o FROM Order o
            WHERE o.eventId = :eventId
              AND o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PENDING_PAYMENT
              AND o.expiredAt IS NOT NULL
              AND o.expiredAt <= CURRENT_TIMESTAMP
            """)
    List<Order> findExpiredPendingOrdersByEventId(@Param("eventId") Long eventId);

    List<Order> findByEventIdAndStatus(Long eventId, OrderStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
            SET o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.CANCELLED
            WHERE o.id = :orderId
              AND o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PENDING_PAYMENT
            """)
    int cancelPendingOrder(@Param("orderId") Long orderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
            SET o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.EXPIRED
            WHERE o.id = :orderId
              AND o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PENDING_PAYMENT
              AND o.expiredAt IS NOT NULL
              AND o.expiredAt <= CURRENT_TIMESTAMP
            """)
    int expirePendingOrder(@Param("orderId") Long orderId);

    @Query("""
            SELECT new com.trungpd.eventticketplatform.finance.payout.dto.PayoutRevenueProjection(
                   COALESCE(SUM(o.totalTicketAmount), 0),
                   COALESCE(SUM(o.discountAmount), 0),
                   COALESCE(SUM(o.platformFee), 0),
                   COALESCE(SUM(o.commissionFee), 0),
                   COUNT(o.id)
            )
            FROM Order o
            WHERE o.eventId = :eventId
              AND o.status = :status
            """)
    Optional<com.trungpd.eventticketplatform.finance.payout.dto.PayoutRevenueProjection> sumRevenueByEventIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("status") OrderStatus status);

    @Modifying
    @Query("""
            UPDATE Order o
            SET o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PAID,
                o.paidAt = :paidAt,
                o.paymentTransactionId = :transactionId
            WHERE o.id = :orderId
              AND o.status = com.trungpd.eventticketplatform.orders.enums.OrderStatus.PENDING_PAYMENT
              AND o.finalAmount = :amount
              AND (o.expiredAt IS NULL OR o.expiredAt > CURRENT_TIMESTAMP)
            """)
    int markPaidIfPending(
            @Param("orderId") Long orderId,
            @Param("transactionId") Long transactionId,
            @Param("amount") Long amount,
            @Param("paidAt") LocalDateTime paidAt);
}
