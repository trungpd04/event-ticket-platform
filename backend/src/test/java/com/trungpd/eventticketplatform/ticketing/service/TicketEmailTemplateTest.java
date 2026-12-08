package com.trungpd.eventticketplatform.ticketing.service;

import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.orders.entity.Order;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketEmailTemplateTest {

    @Test
    void shouldIncludeEventNameAndStartTimeInSubjectAndHtmlBody() {
        Event event = new Event();
        event.setTitle("Live <Summer>");
        event.setStartTime(LocalDateTime.of(2027, 1, 15, 19, 30));

        Order order = new Order();
        order.setOrderCode("ORD-123");
        order.setLanguage("vi");

        Ticket ticket = new Ticket();
        ticket.setId(327L);
        ticket.setQrCode("header.payload&signature");

        assertEquals("Vé sự kiện: Live <Summer> - 19:30 15/01/2027 - ORD-123",
                TicketEmailTemplate.subject(order, event));

        String body = TicketEmailTemplate.body(order, event, List.of(ticket));
        assertTrue(body.contains("Live &lt;Summer&gt;"));
        assertTrue(body.contains("19:30 15/01/2027"));
        assertTrue(body.contains("Vé #327"));
        assertTrue(body.contains("header.payload&amp;signature"));
        assertFalse(body.contains("Live <Summer>"));
    }

    @Test
    void shouldRenderEnglishEmailForEnglishOrderLanguage() {
        Event event = new Event();
        event.setTitle("Summer Live");
        event.setStartTime(LocalDateTime.of(2027, 1, 15, 19, 30));

        Order order = new Order();
        order.setOrderCode("ORD-123");
        order.setLanguage("en");

        Ticket ticket = new Ticket();
        ticket.setId(327L);
        ticket.setQrCode("signed-qr-jwt");

        assertEquals("Event tickets: Summer Live - 19:30 15/01/2027 - ORD-123",
                TicketEmailTemplate.subject(order, event));
        assertTrue(TicketEmailTemplate.body(order, event, List.of(ticket))
                .contains("Your event tickets"));
    }
}
