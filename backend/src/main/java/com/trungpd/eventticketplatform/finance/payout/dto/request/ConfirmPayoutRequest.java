package com.trungpd.eventticketplatform.finance.payout.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ConfirmPayoutRequest {
    @NotNull(message = "{error.validation.paid-at-required}")
    private LocalDateTime paidAt;
}
