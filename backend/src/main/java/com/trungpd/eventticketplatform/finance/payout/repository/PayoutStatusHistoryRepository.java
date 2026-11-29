package com.trungpd.eventticketplatform.finance.payout.repository;

import com.trungpd.eventticketplatform.finance.payout.entity.PayoutStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PayoutStatusHistoryRepository extends JpaRepository<PayoutStatusHistory, Long> {
    List<PayoutStatusHistory> findByPayoutIdOrderByCreatedAtAsc(Long payoutId);
}
