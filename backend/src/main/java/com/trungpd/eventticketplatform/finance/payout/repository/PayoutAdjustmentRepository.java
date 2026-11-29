package com.trungpd.eventticketplatform.finance.payout.repository;

import com.trungpd.eventticketplatform.finance.payout.entity.PayoutAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PayoutAdjustmentRepository extends JpaRepository<PayoutAdjustment, Long> {
    List<PayoutAdjustment> findByPayoutIdOrderByCreatedAtAsc(Long payoutId);
}
