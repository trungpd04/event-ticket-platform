package com.trungpd.eventticketplatform.finance.payout.entity;

import com.trungpd.eventticketplatform.common.entity.BaseEntity;
import com.trungpd.eventticketplatform.finance.payout.PayoutAdjustmentType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payout_adjustments")
@Getter
@Setter
@NoArgsConstructor
public class PayoutAdjustment extends BaseEntity {
    @Column(name = "payout_id", nullable = false)
    private Long payoutId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private PayoutAdjustmentType type;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;
}
