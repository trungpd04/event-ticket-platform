package com.trungpd.eventticketplatform.finance.payout.entity;

import com.trungpd.eventticketplatform.common.entity.BaseEntity;
import com.trungpd.eventticketplatform.finance.payout.PayoutStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payout_status_history")
@Getter
@Setter
@NoArgsConstructor
public class PayoutStatusHistory extends BaseEntity {
    @Column(name = "payout_id", nullable = false)
    private Long payoutId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private PayoutStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private PayoutStatus toStatus;

    @Column(name = "actor_id", nullable = false)
    private Long actorId;

    @Column(name = "reason", length = 500)
    private String reason;
}
