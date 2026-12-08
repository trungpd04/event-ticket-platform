package com.trungpd.eventticketplatform.operations.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import com.trungpd.eventticketplatform.ticketing.enums.TicketStatus;
import com.trungpd.eventticketplatform.ticketing.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit test cho cơ chế chống gian lận ở tầng vé:
 * - Vé chỉ được dùng một lần (markUsed trả về 0 => báo đã dùng).
 * - Mỗi lần quét được đếm; quét lặp lại nhiều lần sẽ gắn cờ nghi vấn.
 */
@ExtendWith(MockitoExtension.class)
class TicketCheckInServiceTest {

    @Mock private TicketRepository ticketRepository;

    @InjectMocks
    private TicketCheckInService ticketCheckInService;

    private static final Long TICKET_ID = 100L;

    private Ticket ticket;

    @BeforeEach
    void setUp() {
        ticket = new Ticket();
        ticket.setId(TICKET_ID);
        ticket.setStatus(TicketStatus.PAID);
        ticket.setScanAttempts(0);
        ticket.setFlagged(false);
    }

    @Test
    void consume_shouldMarkTicketUsedAndRecordScan() {
        when(ticketRepository.markUsed(TICKET_ID)).thenReturn(1);
        when(ticketRepository.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(ticket));

        ticketCheckInService.consume(TICKET_ID);

        ArgumentCaptor<Ticket> captured = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captured.capture());

        Ticket saved = captured.getValue();
        assertEquals(1, saved.getScanAttempts());
        assertNotNull(saved.getFirstScannedAt());
        assertEquals(false, saved.getFlagged());
    }

    @Test
    void consume_shouldFail_whenTicketAlreadyUsedConcurrently() {
        when(ticketRepository.markUsed(TICKET_ID)).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> ticketCheckInService.consume(TICKET_ID));

        assertEquals("error.ticket.already-used", ex.getMessageKey());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void registerSuspiciousScan_shouldFlagTicketAtThreshold() {
        ticket.setScanAttempts(2);
        when(ticketRepository.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(ticket));

        assertTrue(ticketCheckInService.registerSuspiciousScan(TICKET_ID));

        ArgumentCaptor<Ticket> captured = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captured.capture());

        Ticket saved = captured.getValue();
        assertEquals(3, saved.getScanAttempts());
        assertTrue(saved.getFlagged());
    }

    @Test
    void registerSuspiciousScan_shouldIgnoreUnknownTicket() {
        when(ticketRepository.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.empty());

        assertFalse(ticketCheckInService.registerSuspiciousScan(TICKET_ID));

        verify(ticketRepository, never()).save(any());
    }

    @Test
    void registerSuspiciousScan_shouldIgnoreCameraBurstWithinFiveSeconds() {
        ticket.setScanAttempts(1);
        ticket.setLastScanAttemptAt(LocalDateTime.now().minusSeconds(2));
        when(ticketRepository.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(ticket));

        assertFalse(ticketCheckInService.registerSuspiciousScan(TICKET_ID));

        assertEquals(1, ticket.getScanAttempts());
        verify(ticketRepository, never()).save(any());
    }
}
