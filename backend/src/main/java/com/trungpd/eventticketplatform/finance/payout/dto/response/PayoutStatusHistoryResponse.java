package com.trungpd.eventticketplatform.finance.payout.dto.response;

import com.trungpd.eventticketplatform.finance.payout.PayoutStatus;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class PayoutStatusHistoryResponse {
    private PayoutStatus fromStatus;
    private PayoutStatus toStatus;
    private Long actorId;
    private String reason;
    private LocalDateTime createdAt;
}
