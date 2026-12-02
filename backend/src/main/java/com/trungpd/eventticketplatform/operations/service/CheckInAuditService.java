package com.trungpd.eventticketplatform.operations.service;

import com.trungpd.eventticketplatform.common.constant.Constants;
import com.trungpd.eventticketplatform.common.util.DataUtils;
import com.trungpd.eventticketplatform.events.dto.response.OptionSetValueResponse;
import com.trungpd.eventticketplatform.events.service.OptionSetService;
import com.trungpd.eventticketplatform.operations.entity.CheckInLog;
import com.trungpd.eventticketplatform.operations.enums.CheckInResult;
import com.trungpd.eventticketplatform.operations.repository.CheckInLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Writes the check-in audit trail in an isolated transaction so that failed scans are still
 * persisted even when the main check-in transaction rolls back.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckInAuditService {

    private static final int MAX_DETAIL_LENGTH = 500;
    private static final int MAX_USER_AGENT_LENGTH = 500;
    private static final int MAX_IP_LENGTH = 60;

    /** Results that indicate a forged / unreadable QR and therefore count towards brute-force limits. */
    private static final Set<CheckInResult> BRUTE_FORCE_RESULTS = Set.of(
            CheckInResult.INVALID_QR,
            CheckInResult.INVALID_SIGNATURE,
            CheckInResult.TICKET_MISMATCH
    );

    /** Results that are worth surfacing to organizers as potential fraud. */
    public static final Set<CheckInResult> SUSPICIOUS_RESULTS = Set.of(
            CheckInResult.DUPLICATE_SCAN,
            CheckInResult.INVALID_QR,
            CheckInResult.INVALID_SIGNATURE,
            CheckInResult.TICKET_MISMATCH,
            CheckInResult.RATE_LIMITED
    );

    private final CheckInLogRepository checkInLogRepository;
    private final OptionSetService optionSetService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long checkerId, Long eventId, Long ticketId, CheckInResult result,
                       String detail, String ipAddress, String userAgent) {
        try {
            checkInLogRepository.save(CheckInLog.builder()
                    .checkerId(checkerId)
                    .eventId(eventId)
                    .ticketId(ticketId)
                    .result(result)
                    .detail(truncate(detail, MAX_DETAIL_LENGTH))
                    .ipAddress(truncate(ipAddress, MAX_IP_LENGTH))
                    .userAgent(truncate(userAgent, MAX_USER_AGENT_LENGTH))
                    .build());
        } catch (Exception e) {
            // Auditing must never break the check-in flow.
            log.warn("Failed to persist check-in audit log: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public boolean isRateLimited(Long checkerId) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(1);
        long failures = checkInLogRepository.countByCheckerIdAndResultInAndCreatedAtAfter(
                checkerId, BRUTE_FORCE_RESULTS, since);

        OptionSetValueResponse optionSetResponse = optionSetService.getOptionSetValueByOptionSetCodeAndCode(
                Constants.OptionSet.CheckIn.CODE,
                Constants.OptionSet.CheckIn.MAX_FAILURES_PER_MINUTE
        );

        return failures >= DataUtils.configInt(optionSetResponse.getValue(), 20);
    }

    @Transactional(readOnly = true)
    public String describePreviousCheckIn(Long ticketId) {
        return checkInLogRepository.findFirstByTicketIdAndResultOrderByCreatedAtAsc(ticketId, CheckInResult.SUCCESS)
                .map(logEntry -> "first valid check-in at " + logEntry.getCreatedAt()
                        + " by checker #" + logEntry.getCheckerId())
                .orElse("no previous successful check-in found");
    }

    @Transactional(readOnly = true)
    public List<CheckInResult> suspiciousResults() {
        return List.copyOf(SUSPICIOUS_RESULTS);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
