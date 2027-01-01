package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trungpd.eventticketprocess.domain.*;
import com.trungpd.eventticketprocess.repository.*;
import com.trungpd.eventticketprocess.support.TicketEmailContent;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * Core payment confirmation logic triggered from queued SePay webhook payloads.
 * <p>
 * Idempotency is guaranteed at three levels so retries or duplicate deliveries are harmless:
 * <ol>
 *   <li>Unique bank transaction id in payment_transactions (checked first).</li>
 *   <li>Atomic conditional update markPaidIfPending (only PENDING_PAYMENT with exact amount and unexpired).</li>
 *   <li>Transaction rollback of order status + ticket confirmation if reserved ticket count mismatches.</li>
 * </ol>
 * Note: money arriving for unknown codes, mismatched amounts or expired orders is recorded in
 * payment_transactions for audit/reconciliation, but never auto-marks the order PAID.
 */
@Service
public class SePayWebhookPaymentService {

    private static final Logger log = LoggerFactory.getLogger(SePayWebhookPaymentService.class);
    private static final String PROVIDER_SEPAY = "SEPAY";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ObjectMapper objectMapper;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final TicketRepository ticketRepository;
    private final PromotionRepository promotionRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String fromEmail;

    public SePayWebhookPaymentService(
            ObjectMapper objectMapper,
            PaymentTransactionRepository paymentTransactionRepository,
            OrderRepository orderRepository,
            OrderDetailRepository orderDetailRepository,
            TicketRepository ticketRepository,
            PromotionRepository promotionRepository,
            EventRepository eventRepository,
            UserRepository userRepository,
            JavaMailSender mailSender,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:}") String fromEmail) {
        this.objectMapper = objectMapper;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.ticketRepository = ticketRepository;
        this.promotionRepository = promotionRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.mailEnabled = mailEnabled;
        this.fromEmail = fromEmail;
    }

    public record ProcessResult(boolean success, String message) {}

    /**
     * Executes in a single transaction. Permanent format errors return success=false (no retry);
     * business-mismatch cases return success=true so the inbox entry is acknowledged and stops retrying;
     * unexpected system/ticket exceptions propagate to trigger rollback and inbox retry.
     */
    @Transactional
    public ProcessResult process(String rawPayload) {
        JsonNode payload;
        try {
            payload = objectMapper.readValue(rawPayload, JsonNode.class);
        } catch (Exception e) {
            log.warn("Unable to parse SePay webhook payload", e);
            return new ProcessResult(false, "Invalid payload");
        }

        JsonNode idNode = payload.get("id");
        if (idNode == null || idNode.isNull()) {
            return new ProcessResult(false, "Missing transaction id");
        }
        String externalTransactionId = idNode.asText();

        if (paymentTransactionRepository.existsByExternalTransactionIdAndProvider(externalTransactionId, PROVIDER_SEPAY)) {
            log.info("SePay webhook transaction {} already processed", externalTransactionId);
            return new ProcessResult(true, null);
        }

        long transferAmount = payload.path("transferAmount").asLong(0L);
        String code = payload.path("code").isTextual() ? payload.get("code").asText() : null;
        String transferType = payload.path("transferType").asText("");

        PaymentTransaction transaction = new PaymentTransaction(
                externalTransactionId, PROVIDER_SEPAY, transferAmount, "RECEIVED", rawPayload);
        transaction.setPaymentCode(code);
        paymentTransactionRepository.save(transaction);

        if (!"in".equalsIgnoreCase(transferType)) {
            return new ProcessResult(true, null);
        }
        if (code == null || code.isBlank()) {
            log.info("SePay webhook transaction {} has no payment code", externalTransactionId);
            return new ProcessResult(true, null);
        }

        Order order = orderRepository.findByPaymentCode(code).orElse(null);
        if (order == null) {
            log.warn("SePay webhook transaction {}: order not found for code {}", externalTransactionId, code);
            return new ProcessResult(true, "Order not found");
        }

        transaction.setOrderId(order.getId());
        paymentTransactionRepository.save(transaction);

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            log.info("SePay webhook transaction {}: order {} is not pending payment", externalTransactionId, order.getId());
            return new ProcessResult(true, null);
        }

        LocalDateTime now = LocalDateTime.now();
        if (order.getExpiredAt() != null && order.getExpiredAt().isBefore(now)) {
            log.warn("SePay webhook transaction {}: order {} expired", externalTransactionId, order.getId());
            return new ProcessResult(true, "Order expired");
        }

        Long expectedAmount = order.getFinalAmount();
        if (expectedAmount == null || expectedAmount != transferAmount) {
            log.warn("SePay webhook transaction {}: amount mismatch. Expected {}, actual {}",
                    externalTransactionId, expectedAmount, transferAmount);
            return new ProcessResult(true, "Amount mismatch");
        }

        int updated = orderRepository.markPaidIfPending(
                order.getId(), transaction.getId(), expectedAmount, now);
        if (updated == 0) {
            log.info("SePay webhook transaction {}: order {} was already paid or amount changed",
                    externalTransactionId, order.getId());
            return new ProcessResult(true, null);
        }

        if (order.getPromotionId() != null) {
            promotionRepository.incrementUsedCount(order.getPromotionId());
        }

        confirmTickets(order);
        log.info("SePay webhook transaction {}: order {} marked as PAID", externalTransactionId, order.getId());
        return new ProcessResult(true, null);
    }

    /**
     * Marks reserved tickets PAID atomically and generates missing QR JWT codes signed with the
     * event secret key. Throws on any inconsistency so the surrounding transaction rolls back.
     */
    private void confirmTickets(Order order) {
        List<OrderDetail> details = orderDetailRepository.findByOrderId(order.getId());
        List<Long> detailIds = details.stream().map(OrderDetail::getId).toList();
        if (detailIds.isEmpty()) {
            throw new IllegalStateException("No order details found for order " + order.getId());
        }

        int expected = details.stream()
                .mapToInt(d -> d.getQuantity() == null ? 0 : d.getQuantity())
                .sum();
        int confirmed = ticketRepository.markPaidByOrderDetailIds(detailIds);
        if (confirmed != expected) {
            log.error("Confirmed {}/{} reserved tickets for order {}; rolling payment back",
                    confirmed, expected, order.getId());
            throw new IllegalStateException("Not enough reserved tickets for order " + order.getId());
        }

        Event event = eventRepository.findById(order.getEventId())
                .orElseThrow(() -> new IllegalStateException("Event not found for order " + order.getId()));
        if (event.getSecretKey() == null || event.getSecretKey().isBlank()) {
            throw new IllegalStateException("Missing secret key for event " + event.getId());
        }

        List<Ticket> tickets = ticketRepository.findByOrderDetailIdIn(detailIds);
        tickets.forEach(ticket -> {
            if (ticket.getQrCode() == null || ticket.getQrCode().isBlank()) {
                ticket.setQrCode(generateQr(ticket, order, event));
            }
        });
        ticketRepository.saveAll(tickets);

        sendTicketEmail(order, event, tickets);
    }

    /** Best-effort ticket email: disabled via MAIL_ENABLED and never rolls back a successful payment. */
    private void sendTicketEmail(Order order, Event event, List<Ticket> tickets) {
        if (!mailEnabled) {
            return;
        }
        try {
            User user = userRepository.findById(order.getCustomerId()).orElse(null);
            if (user == null || user.getEmail() == null) {
                return;
            }
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (fromEmail != null && !fromEmail.isBlank()) {
                helper.setFrom(fromEmail);
            }
            helper.setTo(user.getEmail());
            helper.setSubject(TicketEmailContent.subject(order, event));
            helper.setText(TicketEmailContent.body(order, event, tickets), true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send ticket email for order {}", order.getId(), e);
        }
    }

    /** Builds the signed check-in JWT with the exact same claims as backend TicketQrService. */
    private String generateQr(Ticket ticket, Order order, Event event) {
        String secret = event.getSecretKey();
        String padded = secret + "=".repeat((4 - secret.length() % 4) % 4);
        SecretKey key = Keys.hmacShaKeyFor(Base64.getUrlDecoder().decode(padded));
        byte[] jtiBytes = new byte[16];
        RANDOM.nextBytes(jtiBytes);
        String jti = Base64.getUrlEncoder().withoutPadding().encodeToString(jtiBytes);

        return Jwts.builder()
                .subject(String.valueOf(ticket.getId()))
                .id(jti)
                .issuedAt(new Date())
                .expiration(Date.from(event.getEndTime().atZone(ZoneId.systemDefault()).toInstant()))
                .claim("v", 1)
                .claim("eid", event.getId())
                .claim("ttid", ticket.getTicketTypeId())
                .claim("oid", order.getId())
                .claim("odid", ticket.getOrderDetailId())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
