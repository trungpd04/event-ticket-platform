package com.trungpd.eventticketplatform.operations.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.mapper.PaginationMapper;
import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.trungpd.eventticketplatform.events.repository.EventCheckerRepository;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.identity.entity.Role;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import com.trungpd.eventticketplatform.operations.dto.request.CheckInRequest;
import com.trungpd.eventticketplatform.operations.dto.response.CheckInLogResponse;
import com.trungpd.eventticketplatform.operations.dto.response.CheckInResponse;
import com.trungpd.eventticketplatform.operations.entity.CheckInLog;
import com.trungpd.eventticketplatform.operations.enums.CheckInResult;
import com.trungpd.eventticketplatform.operations.repository.CheckInLogRepository;
import com.trungpd.eventticketplatform.ticketing.dto.TicketQrPayload;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import com.trungpd.eventticketplatform.ticketing.entity.TicketType;
import com.trungpd.eventticketplatform.ticketing.enums.TicketStatus;
import com.trungpd.eventticketplatform.ticketing.repository.TicketRepository;
import com.trungpd.eventticketplatform.ticketing.repository.TicketTypeRepository;
import com.trungpd.eventticketplatform.ticketing.service.TicketQrService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CheckInService implements ICheckInService {

    private final TicketRepository ticketRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final EventRepository eventRepository;
    private final EventCheckerRepository eventCheckerRepository;
    private final TicketQrService ticketQrService;
    private final TicketCheckInService ticketCheckInService;
    private final CheckInAuditService checkInAuditService;
    private final CheckInLogRepository checkInLogRepository;
    private final IUserService userService;
    private final PaginationMapper paginationMapper;
    private final IUserService userService;

    @Override
    public CheckInResponse checkIn(Long checkerUserId, CheckInRequest request, String ipAddress, String userAgent) {
        String token = request.getQrCode();

        // Brute-force protection: a checker hammering invalid codes is throttled before any parsing.
        if (checkInAuditService.isRateLimited(checkerUserId)) {
            checkInAuditService.record(checkerUserId, null, null, CheckInResult.RATE_LIMITED,
                    "too many invalid scans within 1 minute", ipAddress, userAgent);
            throw new BusinessException("error.checkin.too-many-attempts");
        }

        Long eventId = null;
        Long ticketId = null;

        try {
            eventId = ticketQrService.parseEventId(token);

            Event event = eventRepository.findById(eventId)
                    .orElseThrow(() -> new NotFoundException("error.event.not-found"));

            TicketQrPayload payload = ticketQrService.verify(token, event);
            ticketId = payload.ticketId();

            if (event.getStatus() != EventStatus.ONGOING) {
                throw new BusinessException("error.checkin.event-not-ongoing");
            }

            if (!eventCheckerRepository.existsByEventIdAndCheckerId(eventId, checkerUserId)) {
                throw new BusinessException("error.checkin.not-assigned");
            }

            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new NotFoundException("error.ticket.not-found"));

            validateTicketMatchesPayload(ticket, payload, eventId);

            if (ticket.getStatus() == TicketStatus.USED) {
                // Ticket reuse: someone shared the QR (screenshot / resale). Record it and flag
                // the ticket once the same code keeps showing up.
                ticketCheckInService.registerSuspiciousScan(ticketId);
                throw new BusinessException("error.ticket.already-used");
            }

            if (ticket.getStatus() != TicketStatus.PAID) {
                throw new BusinessException("error.ticket.not-paid");
            }

            if (Boolean.TRUE.equals(ticket.getFlagged())) {
                throw new BusinessException("error.checkin.ticket-flagged");
            }

            ticketCheckInService.consume(ticketId);

            TicketType ticketType = ticketTypeRepository.findById(ticket.getTicketTypeId()).orElse(null);

            checkInAuditService.record(checkerUserId, eventId, ticketId, CheckInResult.SUCCESS,
                    "ticket " + ticketId + " checked in", ipAddress, userAgent);

            return CheckInResponse.builder()
                    .ticketId(ticket.getId())
                    .eventId(event.getId())
                    .eventName(event.getTitle())
                    .ticketTypeName(ticketType != null ? ticketType.getName() : null)
                    .status(TicketStatus.USED)
                    .checkedInAt(LocalDateTime.now())
                    .build();
        } catch (BusinessException e) {
            String detail = e.getMessageKey();
            if ("error.ticket.already-used".equals(e.getMessageKey()) && ticketId != null) {
                detail = detail + "; " + checkInAuditService.describePreviousCheckIn(ticketId);
            }
            checkInAuditService.record(checkerUserId, eventId, ticketId, mapResult(e.getMessageKey()),
                    detail, ipAddress, userAgent);
            log.warn("Check-in rejected for checker {} (event {}, ticket {}): {}",
                    checkerUserId, eventId, ticketId, e.getMessageKey());
            throw e;
        }
    }

    @Override
    public PagedResponse<CheckInLogResponse> logs(Long userId, Long eventId, CheckInResult result,
                                                  boolean onlySuspicious, int page, int size) {
        User user = userService.findById(userId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        if (!user.getRoles().contains(Role.ADMIN) && !Objects.equals(event.getOrganizerId(), user.getId())) {
            throw new BusinessException("error.checkin.not-event-owner");
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<CheckInLog> logs;
        if (onlySuspicious) {
            Set<CheckInResult> suspicious = CheckInAuditService.SUSPICIOUS_RESULTS;
            logs = checkInLogRepository.findByEventIdAndResultIn(eventId, suspicious, pageable);
        } else if (result != null) {
            logs = checkInLogRepository.findByEventIdAndResult(eventId, result, pageable);
        } else {
            logs = checkInLogRepository.findByEventId(eventId, pageable);
        }

        return paginationMapper.toPagedResponse(logs.map(this::toLogResponse));
    }

    private CheckInLogResponse toLogResponse(CheckInLog logEntry) {
        return CheckInLogResponse.builder()
                .id(logEntry.getId())
                .eventId(logEntry.getEventId())
                .ticketId(logEntry.getTicketId())
                .checkerId(logEntry.getCheckerId())
                .result(logEntry.getResult())
                .detail(logEntry.getDetail())
                .ipAddress(logEntry.getIpAddress())
                .userAgent(logEntry.getUserAgent())
                .createdAt(logEntry.getCreatedAt())
                .build();
    }

    private CheckInResult mapResult(String messageKey) {
        if (messageKey == null) return CheckInResult.ERROR;
        return switch (messageKey) {
            case "error.checkin.invalid-qr" -> CheckInResult.INVALID_QR;
            case "error.checkin.invalid-signature" -> CheckInResult.INVALID_SIGNATURE;
            case "error.checkin.event-not-ongoing" -> CheckInResult.EVENT_NOT_ONGOING;
            case "error.event.not-found" -> CheckInResult.EVENT_NOT_FOUND;
            case "error.checkin.not-assigned" -> CheckInResult.NOT_ASSIGNED;
            case "error.ticket.not-found" -> CheckInResult.TICKET_NOT_FOUND;
            case "error.checkin.ticket-event-mismatch" -> CheckInResult.TICKET_MISMATCH;
            case "error.ticket.not-paid" -> CheckInResult.NOT_PAID;
            case "error.ticket.already-used" -> CheckInResult.DUPLICATE_SCAN;
            case "error.checkin.ticket-flagged" -> CheckInResult.DUPLICATE_SCAN;
            case "error.checkin.too-many-attempts" -> CheckInResult.RATE_LIMITED;
            default -> CheckInResult.ERROR;
        };
    }

    private void validateTicketMatchesPayload(Ticket ticket, TicketQrPayload payload, Long eventId) {
        if (!Objects.equals(ticket.getEventId(), eventId)
                || !Objects.equals(ticket.getEventId(), payload.eventId())
                || !Objects.equals(ticket.getTicketTypeId(), payload.ticketTypeId())
                || !Objects.equals(ticket.getOrderDetailId(), payload.orderDetailId())) {
            throw new BusinessException("error.checkin.ticket-event-mismatch");
        }
    }
}
