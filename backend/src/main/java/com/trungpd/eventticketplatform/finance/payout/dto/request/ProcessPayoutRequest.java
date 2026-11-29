package com.trungpd.eventticketplatform.finance.payout.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProcessPayoutRequest {
    @NotBlank(message = "{error.validation.transaction-ref-required}")
    @Size(max = 255)
    private String transactionRef;

    @NotNull(message = "{error.payout.proof-required}")
    private Long proofFileId;

    @NotNull(message = "{error.payout.initiated-at-required}")
    private LocalDateTime initiatedAt;

    @NotBlank(message = "{error.payout.source-bank-required}")
    @Size(max = 30)
    private String sourceBankCode;
}
