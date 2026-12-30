package com.trungpd.eventticketplatform.events.dto.request;

import com.trungpd.eventticketplatform.events.entity.EventStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateEventStatusRequest {

    @NotNull(message = "{error.validation.event-status-required}")
    private EventStatus status;

    private Long feePolicyId;

    @Size(max = 1000, message = "{error.validation.rejection-reason-too-long}")
    private String rejectionReason;

}
