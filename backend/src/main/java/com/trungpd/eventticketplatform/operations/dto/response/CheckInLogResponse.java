package com.trungpd.eventticketplatform.operations.dto.response;

import com.trungpd.eventticketplatform.operations.enums.CheckInResult;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CheckInLogResponse {
    private Long id;
    private Long eventId;
    private Long ticketId;
    private Long checkerId;
    private CheckInResult result;
    private String detail;
    private String ipAddress;
    private String userAgent;
    private LocalDateTime createdAt;
}
