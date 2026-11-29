package com.trungpd.eventticketplatform.finance.payout.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ApprovePayoutRequest {

    @Valid
    private List<PayoutAdjustmentRequest> adjustments = new ArrayList<>();

    @Size(max = 500, message = "{error.validation.note-too-long}")
    private String note;

}
