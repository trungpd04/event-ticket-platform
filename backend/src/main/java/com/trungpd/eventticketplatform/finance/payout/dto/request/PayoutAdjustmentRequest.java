package com.trungpd.eventticketplatform.finance.payout.dto.request;

import com.trungpd.eventticketplatform.finance.payout.PayoutAdjustmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PayoutAdjustmentRequest {
    @NotNull
    private PayoutAdjustmentType type;

    @NotNull
    @Positive(message = "{error.validation.amount-positive}")
    private Long amount;

    @NotBlank(message = "{error.payout.adjustment-reason-required}")
    @Size(max = 500)
    private String reason;
}
