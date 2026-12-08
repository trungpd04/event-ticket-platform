package com.trungpd.eventticketplatform.operations.service;

import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.operations.dto.request.CheckInRequest;
import com.trungpd.eventticketplatform.operations.dto.response.CheckInLogResponse;
import com.trungpd.eventticketplatform.operations.dto.response.CheckInResponse;
import com.trungpd.eventticketplatform.operations.enums.CheckInResult;

public interface ICheckInService {

    CheckInResponse checkIn(Long checkerUserId, CheckInRequest request, String ipAddress, String userAgent);

    PagedResponse<CheckInLogResponse> logs(Long userId, Long eventId, CheckInResult result,
                                           boolean onlySuspicious, int page, int size);
}
