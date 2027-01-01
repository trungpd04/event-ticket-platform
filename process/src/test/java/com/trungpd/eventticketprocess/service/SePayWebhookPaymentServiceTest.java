package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trungpd.eventticketprocess.domain.*;
import com.trungpd.eventticketprocess.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SePayWebhookPaymentServiceTest {

    private PaymentTransactionRepository paymentTransactionRepository;
    private OrderRepository orderRepository;
    private OrderDetailRepository orderDetailRepository;
    private TicketRepository ticketRepository;
    private PromotionRepository promotionRepository;
    private EventRepository eventRepository;
    private UserRepository userRepository;
    private JavaMailSender mailSender;
    private SePayWebhookPaymentService service;

    @BeforeEach
    void setUp() {
        paymentTransactionRepository = mock(PaymentTransactionRepository.class);
        orderRepository = mock(OrderRepository.class);
        orderDetailRepository = mock(OrderDetailRepository.class);
        ticketRepository = mock(TicketRepository.class);
        promotionRepository = mock(PromotionRepository.class);
        eventRepository = mock(EventRepository.class);
        userRepository = mock(UserRepository.class);
        mailSender = mock(JavaMailSender.class);
        service = new SePayWebhookPaymentService(
                new ObjectMapper(), paymentTransactionRepository, orderRepository, orderDetailRepository,
                ticketRepository, promotionRepository, eventRepository, userRepository,
                mailSender, false, "");
    }

    private String payload(long id, String type, long amount, String code) {
        return """
                {"id":%d,"transferType":"%s","transferAmount":%d,"code":%s}
                """.formatted(id, type, amount, code == null ? "null" : "\"" + code + "\"");
    }

    private Order mockOrder(long id, OrderStatus status, long finalAmount, LocalDateTime expiredAt) {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(id);
        when(order.getStatus()).thenReturn(status);
        when(order.getFinalAmount()).thenReturn(finalAmount);
        when(order.getExpiredAt()).thenReturn(expiredAt);
        return order;
    }

    @Test
    void process_rejectsInvalidJsonOrMissingId() {
        assertThat(service.process("not-json").success()).isFalse();
        assertThat(service.process("{\"transferAmount\":1000}").success()).isFalse();
        verifyNoInteractions(paymentTransactionRepository, orderRepository);
    }

    @Test
    void process_skipsAlreadyRecordedTransactionId() {
        when(paymentTransactionRepository.existsByExternalTransactionIdAndProvider("123", "SEPAY")).thenReturn(true);

        SePayWebhookPaymentService.ProcessResult result = service.process(payload(123, "in", 100000, "DH1"));

        assertThat(result.success()).isTrue();
        verify(paymentTransactionRepository, never()).save(any());
        verify(orderRepository, never()).findByPaymentCode(anyString());
    }

    @Test
    void process_ignoresOutgoingTransfer() {
        Order order = mockOrder(1L, OrderStatus.PENDING_PAYMENT, 100000L, null);
        when(orderRepository.findByPaymentCode("DH1")).thenReturn(Optional.of(order));

        SePayWebhookPaymentService.ProcessResult result = service.process(payload(1, "out", 100000, "DH1"));

        assertThat(result.success()).isTrue();
        verify(orderRepository, never()).markPaidIfPending(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void process_handlesOrderNotFoundGracefully() {
        when(orderRepository.findByPaymentCode("MISSING")).thenReturn(Optional.empty());

        SePayWebhookPaymentService.ProcessResult result = service.process(payload(1, "in", 100000, "MISSING"));

        assertThat(result.success()).isTrue();
        verify(paymentTransactionRepository, atLeastOnce()).save(any(PaymentTransaction.class));
        verify(orderRepository, never()).markPaidIfPending(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void process_doesNotPayWhenAmountMismatchOrOrderExpired() {
        Order order = mockOrder(1L, OrderStatus.PENDING_PAYMENT, 200000L, LocalDateTime.now().plusMinutes(10));
        when(orderRepository.findByPaymentCode("DH1")).thenReturn(Optional.of(order));

        SePayWebhookPaymentService.ProcessResult mismatch = service.process(payload(1, "in", 150000, "DH1"));
        assertThat(mismatch.success()).isTrue();

        Order expiredOrder = mockOrder(1L, OrderStatus.PENDING_PAYMENT, 150000L, LocalDateTime.now().minusMinutes(1));
        when(orderRepository.findByPaymentCode("DH1")).thenReturn(Optional.of(expiredOrder));
        SePayWebhookPaymentService.ProcessResult expired = service.process(payload(2, "in", 150000, "DH1"));
        assertThat(expired.success()).isTrue();

        verify(orderRepository, never()).markPaidIfPending(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void process_marksOrderPaidConfirmsTicketsAndQrOnHappyPath() {
        Order order = mockOrder(1L, OrderStatus.PENDING_PAYMENT, 200000L, LocalDateTime.now().plusMinutes(10));
        when(order.getEventId()).thenReturn(10L);
        when(order.getCustomerId()).thenReturn(99L);
        when(orderRepository.findByPaymentCode("DH1")).thenReturn(Optional.of(order));
        when(orderRepository.markPaidIfPending(eq(1L), any(), eq(200000L), any())).thenReturn(1);

        OrderDetail detail = mock(OrderDetail.class);
        when(detail.getId()).thenReturn(50L);
        when(detail.getQuantity()).thenReturn(2);
        when(orderDetailRepository.findByOrderId(1L)).thenReturn(List.of(detail));
        when(ticketRepository.markPaidByOrderDetailIds(List.of(50L))).thenReturn(2);

        Ticket t1 = new Ticket();
        Ticket t2 = new Ticket();
        when(ticketRepository.findByOrderDetailIdIn(List.of(50L))).thenReturn(List.of(t1, t2));

        Event event = mock(Event.class);
        when(event.getSecretKey()).thenReturn("c2VjcmV0LWtleS1mb3ItcGF5bWVudC10ZXN0aW5nLTEyMw");
        when(event.getEndTime()).thenReturn(LocalDateTime.now().plusDays(1));
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));

        SePayWebhookPaymentService.ProcessResult result = service.process(payload(555, "in", 200000, "DH1"));

        assertThat(result.success()).isTrue();
        verify(orderRepository).markPaidIfPending(eq(1L), any(), eq(200000L), any());
        verify(ticketRepository).markPaidByOrderDetailIds(List.of(50L));
        verify(ticketRepository).saveAll(argThat(list -> {
            List<Ticket> ts = (List<Ticket>) list;
            return ts.size() == 2 && ts.stream().allMatch(t -> t.getQrCode() != null && !t.getQrCode().isBlank());
        }));
        verifyNoInteractions(mailSender);
    }

    @Test
    void process_throwsWhenTicketConfirmationCountMismatchSoTransactionRollsBack() {
        Order order = mockOrder(1L, OrderStatus.PENDING_PAYMENT, 100000L, LocalDateTime.now().plusMinutes(10));
        when(order.getEventId()).thenReturn(10L);
        when(orderRepository.findByPaymentCode("DH1")).thenReturn(Optional.of(order));
        when(orderRepository.markPaidIfPending(eq(1L), any(), eq(100000L), any())).thenReturn(1);

        OrderDetail detail = mock(OrderDetail.class);
        when(detail.getId()).thenReturn(50L);
        when(detail.getQuantity()).thenReturn(3);
        when(orderDetailRepository.findByOrderId(1L)).thenReturn(List.of(detail));
        when(ticketRepository.markPaidByOrderDetailIds(List.of(50L))).thenReturn(1);

        assertThatThrownBy(() -> service.process(payload(9, "in", 100000, "DH1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("reserved tickets");
    }
}
