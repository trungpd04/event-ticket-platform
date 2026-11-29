package com.trungpd.eventticketplatform.finance.payout.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FailPayoutRequest {
    @NotBlank
    @Size(max = 500)
    private String reason;
}
