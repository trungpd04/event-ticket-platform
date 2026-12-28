package com.trungpd.eventticketplatform.finance.payout.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.mapper.PaginationMapper;
import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.EventPayoutInfo;
import com.trungpd.eventticketplatform.events.repository.EventPayoutInfoRepository;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.events.service.PlatformConfigService;
import com.trungpd.eventticketplatform.finance.payout.PayoutStatus;
import com.trungpd.eventticketplatform.finance.payout.PayoutAdjustmentType;
import com.trungpd.eventticketplatform.finance.payout.dto.request.*;
import com.trungpd.eventticketplatform.finance.payout.dto.response.PayoutAdjustmentResponse;
import com.trungpd.eventticketplatform.finance.payout.dto.response.PayoutResponse;
import com.trungpd.eventticketplatform.finance.payout.dto.response.PayoutStatusHistoryResponse;
import com.trungpd.eventticketplatform.finance.payout.dto.response.PayoutSummaryResponse;
import com.trungpd.eventticketplatform.finance.payout.entity.PayoutAdjustment;
import com.trungpd.eventticketplatform.finance.payout.entity.PayoutRequest;
import com.trungpd.eventticketplatform.finance.payout.entity.PayoutStatusHistory;
import com.trungpd.eventticketplatform.finance.payout.repository.PayoutAdjustmentRepository;
import com.trungpd.eventticketplatform.finance.payout.repository.PayoutRequestRepository;
import com.trungpd.eventticketplatform.finance.payout.repository.PayoutStatusHistoryRepository;
import com.trungpd.eventticketplatform.common.storage.enums.FileType;
import com.trungpd.eventticketplatform.common.storage.service.FileUploadService;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IEmailService;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PayoutService implements IPayoutService {

    private final EventRepository eventRepository;
    private final EventPayoutInfoRepository eventPayoutInfoRepository;
    private final PayoutRequestRepository payoutRequestRepository;
    private final PayoutAdjustmentRepository payoutAdjustmentRepository;
    private final PayoutStatusHistoryRepository payoutStatusHistoryRepository;
    private final FileUploadService fileUploadService;
    private final PayoutRevenueCalculator revenueCalculator;
    private final PayoutEligibilityService eligibilityService;
    private static final String OPTION_SET_CODE = "PAYOUT_CONFIG";
    private static final String HOLD_DAYS_VALUE_CODE = "HOLD_DAYS";
    private static final int DEFAULT_HOLD_DAYS = 14;

    private final PayoutRequestCodeGenerator codeGenerator;
    private final IUserService userService;
    private final IEmailService emailService;
    private final PaginationMapper paginationMapper;
    private final PlatformConfigService platformConfigService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    @Transactional(readOnly = true)
    public PayoutSummaryResponse getSummary(Long organizerId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        if (!event.getOrganizerId().equals(organizerId)) {
            throw new BusinessException("error.event.not-owner");
        }

        PayoutRevenue revenue = revenueCalculator.calculate(eventId);
        PayoutEligibilityResult eligibility = eligibilityService.check(event, revenue);

        PayoutResponse existing = payoutRequestRepository.findByEventIdAndStatusInOrderByCreatedAtDesc(
                        eventId, List.of(PayoutStatus.PENDING, PayoutStatus.APPROVED, PayoutStatus.PROCESSING, PayoutStatus.FAILED, PayoutStatus.PAID))
                .stream().findFirst()
                .map(this::toResponse)
                .orElse(null);

        return PayoutSummaryResponse.builder()
                .eventId(event.getId())
                .eventTitle(event.getTitle())
                .eventStatus(event.getStatus())
                .canRequest(eligibility.allowed())
                .reason(eligibility.reasonCode())
                .holdUntil(event.getEndTime().plusDays(
                        platformConfigService.getInt(OPTION_SET_CODE, HOLD_DAYS_VALUE_CODE, DEFAULT_HOLD_DAYS)))
                .orderCount(revenue.orderCount())
                .grossTicketAmount(revenue.grossTicketAmount())
                .discountAmount(revenue.discountAmount())
                .grossRevenue(revenue.grossRevenue())
                .platformFee(revenue.platformFee())
                .commissionFee(revenue.commissionFee())
                .netRevenue(revenue.netRevenue())
                .existingPayout(existing)
                .build();
    }

    @Override
    @Transactional
    public PayoutResponse create(Long organizerId, CreatePayoutRequest request) {
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            PayoutRequest existing = payoutRequestRepository.findByIdempotencyKey(request.getIdempotencyKey()).orElse(null);
            if (existing != null) {
                if (!existing.getOrganizerId().equals(organizerId)
                        || !existing.getEventId().equals(request.getEventId())) {
                    throw new BusinessException("error.payout.idempotency-conflict");
                }
                return toResponse(existing);
            }
        }

        Event event = eventRepository.findByIdForUpdate(request.getEventId())
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        if (!event.getOrganizerId().equals(organizerId)) {
            throw new BusinessException("error.event.not-owner");
        }

        PayoutRevenue revenue = revenueCalculator.calculate(event.getId());
        PayoutEligibilityResult eligibility = eligibilityService.check(event, revenue);
        if (!eligibility.allowed()) {
            throw new BusinessException(eligibility.reasonCode());
        }

        EventPayoutInfo bank = eventPayoutInfoRepository.findByEventId(event.getId())
                .orElseThrow(() -> new BusinessException("error.payout.bank-info-required"));

        PayoutRequest payout = new PayoutRequest();
        payout.setRequestCode(codeGenerator.next());
        payout.setOrganizerId(organizerId);
        payout.setEventId(event.getId());
        payout.setOrderCount(revenue.orderCount());
        payout.setGrossTicketAmount(revenue.grossTicketAmount());
        payout.setDiscountAmount(revenue.discountAmount());
        payout.setGrossRevenue(revenue.grossRevenue());
        payout.setPlatformFee(revenue.platformFee());
        payout.setCommissionFee(revenue.commissionFee());
        payout.setNetRevenue(revenue.netRevenue());
        payout.setApprovedNetAmount(revenue.netRevenue());
        payout.setEventEndTimeSnapshot(event.getEndTime());
        payout.setHoldUntil(event.getEndTime().plusDays(platformConfigService.getInt(OPTION_SET_CODE, HOLD_DAYS_VALUE_CODE, DEFAULT_HOLD_DAYS)));
        payout.setBankName(bank.getBankName());
        payout.setAccountNumber(bank.getAccountNumber());
        payout.setAccountHolder(bank.getAccountHolder());
        payout.setStatus(PayoutStatus.PENDING);
        payout.setNote(request.getNote());
        payout.setIdempotencyKey(request.getIdempotencyKey());

        try {
            PayoutRequest saved = payoutRequestRepository.save(payout);
            recordHistory(saved.getId(), null, PayoutStatus.PENDING, organizerId, request.getNote());
            notifyOrganizer(organizerId, "Yêu cầu chi trả đã gửi",
                    "Yêu cầu " + saved.getRequestCode() + " đã được gửi, đang chờ duyệt.");
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("error.payout.already-exists");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PayoutResponse> listByOrganizer(Long organizerId, PayoutStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PayoutRequest> result = status == null
                ? payoutRequestRepository.findByOrganizerId(organizerId, pageable)
                : payoutRequestRepository.findByOrganizerIdAndStatus(organizerId, status, pageable);
        return paginationMapper.toPagedResponse(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PayoutResponse getByOrganizer(Long organizerId, Long id) {
        PayoutRequest payout = findOwned(id, organizerId);
        return toResponse(payout);
    }

    @Override
    @Transactional
    public PayoutResponse cancelByOrganizer(Long organizerId, Long id) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        if (!payout.getOrganizerId().equals(organizerId)) {
            throw new BusinessException("error.payout.not-owner");
        }
        if (payout.getStatus() != PayoutStatus.PENDING) {
            throw new BusinessException("error.payout.cannot-cancel");
        }
        payout.setStatus(PayoutStatus.CANCELLED);
        PayoutRequest saved = payoutRequestRepository.save(payout);
        recordHistory(saved.getId(), PayoutStatus.PENDING, PayoutStatus.CANCELLED, organizerId, null);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PayoutResponse> listAll(PayoutStatus status, Long organizerId, Long eventId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PayoutRequest> result = payoutRequestRepository.search(status, organizerId, eventId, pageable);
        return paginationMapper.toPagedResponse(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PayoutResponse get(Long id) {
        PayoutRequest payout = payoutRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        return toResponse(payout);
    }

    @Override
    @Transactional
    public PayoutResponse approve(Long adminId, Long id, ApprovePayoutRequest request) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));

        if (payout.getStatus() != PayoutStatus.PENDING) {
            throw new BusinessException("error.payout.invalid-status");
        }

        List<PayoutAdjustmentRequest> requestedAdjustments = request.getAdjustments() == null
                ? List.of() : request.getAdjustments();
        long adjustmentTotal = requestedAdjustments.stream().mapToLong(this::signedAmount).sum();
        long approvedAmount = payout.getNetRevenue() + adjustmentTotal;
        if (approvedAmount < 0) throw new BusinessException("error.payout.negative-approved-amount");

        payout.setApprovedNetAmount(approvedAmount);
        payout.setStatus(PayoutStatus.APPROVED);
        payout.setApprovedBy(adminId);
        payout.setApprovedAt(LocalDateTime.now());
        payout.setNote(request.getNote());

        PayoutRequest saved = payoutRequestRepository.save(payout);
        for (PayoutAdjustmentRequest adjustmentRequest : requestedAdjustments) {
            PayoutAdjustment adjustment = new PayoutAdjustment();
            adjustment.setPayoutId(saved.getId());
            adjustment.setType(adjustmentRequest.getType());
            adjustment.setAmount(adjustmentRequest.getAmount());
            adjustment.setReason(adjustmentRequest.getReason());
            adjustment.setCreatedBy(adminId);
            payoutAdjustmentRepository.save(adjustment);
        }
        recordHistory(saved.getId(), PayoutStatus.PENDING, PayoutStatus.APPROVED, adminId, request.getNote());
        notifyOrganizer(saved.getOrganizerId(), "Yêu cầu chi trả đã được duyệt",
                "Yêu cầu " + saved.getRequestCode() + " đã được duyệt. Số tiền dự kiến: "
                        + formatCurrency(saved.getApprovedNetAmount()) + " VND.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PayoutResponse reject(Long adminId, Long id, RejectPayoutRequest request) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));

        if (payout.getStatus() != PayoutStatus.PENDING) {
            throw new BusinessException("error.payout.invalid-status");
        }

        payout.setStatus(PayoutStatus.REJECTED);
        payout.setRejectionReason(request.getReason());
        payout.setApprovedBy(adminId);
        payout.setApprovedAt(LocalDateTime.now());

        PayoutRequest saved = payoutRequestRepository.save(payout);
        recordHistory(saved.getId(), PayoutStatus.PENDING, PayoutStatus.REJECTED, adminId, request.getReason());
        notifyOrganizer(saved.getOrganizerId(), "Yêu cầu chi trả bị từ chối",
                "Yêu cầu " + saved.getRequestCode() + " bị từ chối. Lý do: " + saved.getRejectionReason());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PayoutResponse process(Long adminId, Long id, ProcessPayoutRequest request) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));

        if (payout.getStatus() != PayoutStatus.APPROVED) {
            throw new BusinessException("error.payout.invalid-status");
        }

        if (fileUploadService.findById(request.getProofFileId()).getFileType() != FileType.PAYOUT_PROOF) {
            throw new BusinessException("error.payout.invalid-proof");
        }

        payout.setStatus(PayoutStatus.PROCESSING);
        payout.setTransactionRef(request.getTransactionRef());
        payout.setInitiatedAt(request.getInitiatedAt());
        payout.setInitiatedBy(adminId);
        payout.setProofFileId(request.getProofFileId());
        payout.setSourceBankCode(request.getSourceBankCode());

        try {
            PayoutRequest saved = payoutRequestRepository.save(payout);
            recordHistory(saved.getId(), PayoutStatus.APPROVED, PayoutStatus.PROCESSING, adminId,
                    "Transfer initiated: " + saved.getTransactionRef());
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("error.payout.duplicate-transaction-ref");
        }
    }

    @Override
    @Transactional
    public PayoutResponse confirmPaid(Long adminId, Long id, ConfirmPayoutRequest request) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        if (payout.getStatus() != PayoutStatus.PROCESSING) throw new BusinessException("error.payout.invalid-status");
        payout.setStatus(PayoutStatus.PAID);
        payout.setPaidAt(request.getPaidAt());
        payout.setReconciledAt(LocalDateTime.now());
        payout.setReconciledBy(adminId);
        PayoutRequest saved = payoutRequestRepository.save(payout);
        recordHistory(saved.getId(), PayoutStatus.PROCESSING, PayoutStatus.PAID, adminId, "Bank transfer reconciled");
        notifyOrganizer(saved.getOrganizerId(), "Đã chuyển khoản doanh thu",
                "Yêu cầu " + saved.getRequestCode() + " đã được đối soát thành công. Mã giao dịch: "
                        + saved.getTransactionRef() + ". Số tiền: " + formatCurrency(saved.getApprovedNetAmount()) + " VND.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PayoutResponse markFailed(Long adminId, Long id, FailPayoutRequest request) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        if (payout.getStatus() != PayoutStatus.PROCESSING) throw new BusinessException("error.payout.invalid-status");
        payout.setStatus(PayoutStatus.FAILED);
        payout.setFailedAt(LocalDateTime.now());
        payout.setFailureReason(request.getReason());
        PayoutRequest saved = payoutRequestRepository.save(payout);
        recordHistory(saved.getId(), PayoutStatus.PROCESSING, PayoutStatus.FAILED, adminId, request.getReason());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PayoutResponse retry(Long adminId, Long id) {
        PayoutRequest payout = payoutRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        if (payout.getStatus() != PayoutStatus.FAILED) throw new BusinessException("error.payout.invalid-status");
        payout.setStatus(PayoutStatus.APPROVED);
        payout.setTransactionRef(null);
        payout.setProofFileId(null);
        payout.setInitiatedAt(null);
        payout.setInitiatedBy(null);
        payout.setSourceBankCode(null);
        PayoutRequest saved = payoutRequestRepository.save(payout);
        recordHistory(saved.getId(), PayoutStatus.FAILED, PayoutStatus.APPROVED, adminId, "Retry requested");
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportCsv(PayoutStatus status, Long organizerId, Long eventId) {
        StringBuilder csv = new StringBuilder("\uFEFFrequest_code,event_id,organizer_id,status,net_revenue,approved_amount,transaction_ref,created_at,paid_at\n");
        for (PayoutRequest payout : payoutRequestRepository.searchForExport(status, organizerId, eventId)) {
            csv.append(csv(payout.getRequestCode())).append(',').append(payout.getEventId()).append(',')
                    .append(payout.getOrganizerId()).append(',').append(payout.getStatus()).append(',')
                    .append(payout.getNetRevenue()).append(',').append(payout.getApprovedNetAmount()).append(',')
                    .append(csv(payout.getTransactionRef())).append(',').append(csv(payout.getCreatedAt())).append(',')
                    .append(csv(payout.getPaidAt())).append('\n');
        }
        return csv.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public long countPending() {
        return payoutRequestRepository.countByStatus(PayoutStatus.PENDING);
    }

    private PayoutRequest findOwned(Long id, Long organizerId) {
        PayoutRequest payout = payoutRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.payout.not-found"));
        if (!payout.getOrganizerId().equals(organizerId)) {
            throw new BusinessException("error.payout.not-owner");
        }
        return payout;
    }

    private PayoutResponse toResponse(PayoutRequest payout) {
        String eventTitle = eventRepository.findById(payout.getEventId())
                .map(Event::getTitle)
                .orElse(null);

        return PayoutResponse.builder()
                .id(payout.getId())
                .requestCode(payout.getRequestCode())
                .eventId(payout.getEventId())
                .eventTitle(eventTitle)
                .status(payout.getStatus())
                .orderCount(payout.getOrderCount())
                .grossTicketAmount(payout.getGrossTicketAmount())
                .discountAmount(payout.getDiscountAmount())
                .grossRevenue(payout.getGrossRevenue())
                .platformFee(payout.getPlatformFee())
                .commissionFee(payout.getCommissionFee())
                .netRevenue(payout.getNetRevenue())
                .approvedNetAmount(payout.getApprovedNetAmount())
                .eventEndTimeSnapshot(payout.getEventEndTimeSnapshot())
                .holdUntil(payout.getHoldUntil())
                .bankName(payout.getBankName())
                .accountNumber(payout.getAccountNumber())
                .accountHolder(payout.getAccountHolder())
                .note(payout.getNote())
                .rejectionReason(payout.getRejectionReason())
                .approvedBy(payout.getApprovedBy())
                .approvedAt(payout.getApprovedAt())
                .paidAt(payout.getPaidAt())
                .initiatedBy(payout.getInitiatedBy())
                .initiatedAt(payout.getInitiatedAt())
                .failedAt(payout.getFailedAt())
                .failureReason(payout.getFailureReason())
                .reconciledBy(payout.getReconciledBy())
                .reconciledAt(payout.getReconciledAt())
                .sourceBankCode(payout.getSourceBankCode())
                .transactionRef(payout.getTransactionRef())
                .proofFileId(payout.getProofFileId())
                .createdAt(payout.getCreatedAt())
                .updatedAt(payout.getUpdatedAt())
                .adjustments(payoutAdjustmentRepository.findByPayoutIdOrderByCreatedAtAsc(payout.getId()).stream()
                        .map(a -> PayoutAdjustmentResponse.builder()
                                .id(a.getId()).type(a.getType()).amount(a.getAmount()).reason(a.getReason())
                                .createdBy(a.getCreatedBy()).createdAt(a.getCreatedAt()).build())
                        .collect(Collectors.toList()))
                .statusHistory(payoutStatusHistoryRepository.findByPayoutIdOrderByCreatedAtAsc(payout.getId()).stream()
                        .map(h -> PayoutStatusHistoryResponse.builder()
                                .fromStatus(h.getFromStatus()).toStatus(h.getToStatus()).actorId(h.getActorId())
                                .reason(h.getReason()).createdAt(h.getCreatedAt()).build())
                        .collect(Collectors.toList()))
                .build();
    }

    private long signedAmount(PayoutAdjustmentRequest request) {
        return request.getType() == PayoutAdjustmentType.MANUAL_CREDIT
                ? request.getAmount() : -request.getAmount();
    }

    private void recordHistory(Long payoutId, PayoutStatus from, PayoutStatus to, Long actorId, String reason) {
        PayoutStatusHistory history = new PayoutStatusHistory();
        history.setPayoutId(payoutId);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setActorId(actorId);
        history.setReason(reason);
        payoutStatusHistoryRepository.save(history);
    }

    private String csv(Object value) {
        if (value == null) return "";
        return "\"" + value.toString().replace("\"", "\"\"") + "\"";
    }

    private void notifyOrganizer(Long organizerId, String subject, String body) {
        try {
            User user = userService.findById(organizerId);
            if (user != null && user.getEmail() != null && !user.getEmail().isBlank()) {
                emailService.sendTicketEmail(user.getEmail(), subject, body);
            }
        } catch (Exception ignored) {
            // Notification failures must not break the payout transaction.
        }
    }

    private String formatCurrency(long amount) {
        return String.format("%,d", amount).replace(',', '.');
    }
}
