package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Order;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o.id FROM Order o WHERE o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PENDING_PAYMENT AND o.expiredAt IS NOT NULL AND o.expiredAt <= CURRENT_TIMESTAMP")
    List<Long> findExpiredPendingIds();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = com.trungpd.eventticketprocess.domain.OrderStatus.EXPIRED, o.updatedAt = CURRENT_TIMESTAMP WHERE o.id = :id AND o.status = com.trungpd.eventticketprocess.domain.OrderStatus.PENDING_PAYMENT AND o.expiredAt <= CURRENT_TIMESTAMP")
    int expireIfPending(@Param("id") Long id);
}
