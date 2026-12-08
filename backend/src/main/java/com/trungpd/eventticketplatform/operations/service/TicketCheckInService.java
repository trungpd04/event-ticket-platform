package com.trungpd.eventticketplatform.operations.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import com.trungpd.eventticketplatform.ticketing.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketCheckInService {

    private static final int FRAUD_FLAG_THRESHOLD = 3;
    private static final Duration DUPLICATE_SCAN_DEBOUNCE = Duration.ofSeconds(5);

    private final TicketRepository ticketRepository;

    @Transactional
    public void consume(Long ticketId) {
        int updated = ticketRepository.markUsed(ticketId);
        if (updated == 0) {
            throw new BusinessException("error.ticket.already-used");
        }

        Ticket ticket = ticketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new NotFoundException("error.ticket.not-found"));
        registerScan(ticket, LocalDateTime.now());
        ticketRepository.save(ticket);
    }

    @Transactional
    public boolean registerSuspiciousScan(Long ticketId) {
        return ticketRepository.findByIdForUpdate(ticketId)
                .map(ticket -> {
                    LocalDateTime now = LocalDateTime.now();
                    LocalDateTime lastAttempt = ticket.getLastScanAttemptAt();
                    if (lastAttempt != null && lastAttempt.isAfter(now.minus(DUPLICATE_SCAN_DEBOUNCE))) {
                        log.debug("Ignored burst scan for ticket {}", ticketId);
                        return false;
                    }

                    registerScan(ticket, now);
                    ticketRepository.save(ticket);
                    return true;
                })
                .orElse(false);
    }

    private void registerScan(Ticket ticket, LocalDateTime now) {
        int attempts = ticket.getScanAttempts() == null ? 0 : ticket.getScanAttempts();
        attempts++;
        ticket.setScanAttempts(attempts);
        if (ticket.getFirstScannedAt() == null) {
            ticket.setFirstScannedAt(now);
        }
        ticket.setLastScanAttemptAt(now);
        if (attempts >= FRAUD_FLAG_THRESHOLD) {
            ticket.setFlagged(true);
            log.warn("Ticket {} flagged as suspicious after {} scan attempts", ticket.getId(), attempts);
        }
    }
}
