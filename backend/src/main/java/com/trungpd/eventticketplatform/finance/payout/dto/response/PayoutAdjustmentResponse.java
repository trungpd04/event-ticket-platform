package com.trungpd.eventticketplatform.finance.payout.dto.response;

import com.trungpd.eventticketplatform.finance.payout.PayoutAdjustmentType;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class PayoutAdjustmentResponse {
    private Long id;
    private PayoutAdjustmentType type;
    private Long amount;
    private String reason;
    private Long createdBy;
    private LocalDateTime createdAt;
}
