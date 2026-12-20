package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.domain.*;
import com.trungpd.eventticketprocess.lock.DatabaseJobLock;
import com.trungpd.eventticketprocess.repository.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.List;

@Component
public class QrBackfillJob implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(QrBackfillJob.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<EventStatus> QR_EVENT_STATUSES =
            List.of(EventStatus.PUBLISHED, EventStatus.ONGOING, EventStatus.CLOSED);
    private static final String JWT_PREFIX = "eyJ%";

    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final DatabaseJobLock jobLock;
    private final ZoneId timeZone;

    public QrBackfillJob(EventRepository eventRepository, TicketRepository ticketRepository,
                         OrderRepository orderRepository, OrderDetailRepository orderDetailRepository,
                         DatabaseJobLock jobLock,
                         @Value("${app.scheduler.time-zone:Asia/Ho_Chi_Minh}") String timeZone) {
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.jobLock = jobLock;
        this.timeZone = ZoneId.of(timeZone);
    }

    @Override
    public void run(ApplicationArguments args) {
        jobLock.execute(1_006L, () -> {
            int secrets = backfillSecrets();
            int qrCodes = backfillQrCodes();
            log.info("QR backfill completed: {} event secret(s), {} ticket QR code(s)", secrets, qrCodes);
            return secrets + qrCodes;
        }, 0);
    }

    private int backfillSecrets() {
        return eventRepository.findBySecretKeyIsNullAndStatusIn(QR_EVENT_STATUSES).stream()
                .mapToInt(event -> eventRepository.setSecretIfMissing(
                        event.getId(), randomToken(32), QR_EVENT_STATUSES))
                .sum();
    }

    private int backfillQrCodes() {
        int updated = 0;
        for (Ticket ticket : ticketRepository.findLegacyQrTickets(TicketStatus.PAID, JWT_PREFIX)) {
            if (ticket.getOrderDetailId() == null) continue;
            OrderDetail detail = orderDetailRepository.findById(ticket.getOrderDetailId()).orElse(null);
            if (detail == null) continue;
            Order order = orderRepository.findById(detail.getOrderId()).orElse(null);
            Event event = eventRepository.findById(ticket.getEventId()).orElse(null);
            if (order == null || event == null || event.getSecretKey() == null) continue;
            updated += ticketRepository.updateQrIfStillPaidAndLegacy(
                    ticket.getId(), generateQr(ticket, order, event), JWT_PREFIX);
        }
        return updated;
    }

    private String generateQr(Ticket ticket, Order order, Event event) {
        SecretKey key = Keys.hmacShaKeyFor(Base64.getUrlDecoder().decode(pad(event.getSecretKey())));
        return Jwts.builder()
                .subject(String.valueOf(ticket.getId()))
                .id(randomToken(16))
                .issuedAt(new Date())
                .expiration(Date.from(event.getEndTime().atZone(timeZone).toInstant()))
                .claim("v", 1)
                .claim("eid", event.getId())
                .claim("ttid", ticket.getTicketTypeId())
                .claim("oid", order.getId())
                .claim("odid", ticket.getOrderDetailId())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private String randomToken(int bytes) {
        byte[] value = new byte[bytes];
        RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String pad(String value) {
        return value + "=".repeat((4 - value.length() % 4) % 4);
    }
}
