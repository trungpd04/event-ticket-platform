package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Order;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByPaymentCode(String paymentCode);

    @Query("SELECT o.id FROM Order o WHERE o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PENDING_PAYMENT AND o.expiredAt IS NOT NULL AND o.expiredAt <= CURRENT_TIMESTAMP")
    List<Long> findExpiredPendingIds();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
            SET o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PAID,
                o.paidAt = :paidAt,
                o.paymentTransactionId = :transactionId,
                o.updatedAt = CURRENT_TIMESTAMP
            WHERE o.id = :orderId
              AND o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PENDING_PAYMENT
              AND o.finalAmount = :amount
              AND (o.expiredAt IS NULL OR o.expiredAt > CURRENT_TIMESTAMP)
            """)
    int markPaidIfPending(@Param("orderId") Long orderId,
                          @Param("transactionId") Long transactionId,
                          @Param("amount") Long amount,
                          @Param("paidAt") LocalDateTime paidAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = com.trungpd.eventticketprocess.domain.OrderStatus.EXPIRED, o.updatedAt = CURRENT_TIMESTAMP WHERE o.id = :id AND o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PENDING_PAYMENT AND o.expiredAt <= CURRENT_TIMESTAMP")
    int expireIfPending(@Param("id") Long id);
}
