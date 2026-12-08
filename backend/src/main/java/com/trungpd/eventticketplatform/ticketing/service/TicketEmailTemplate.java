package com.trungpd.eventticketplatform.ticketing.service;

import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.orders.entity.Order;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import org.springframework.web.util.HtmlUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;

public final class TicketEmailTemplate {

    private static final DateTimeFormatter EVENT_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private TicketEmailTemplate() {
    }

    public static String subject(Order order, Event event) {
        String pattern = isEnglish(order) ? "Event tickets: %s - %s - %s" : "Vé sự kiện: %s - %s - %s";
        return pattern.formatted(
                sanitizeSubject(event.getTitle()),
                event.getStartTime().format(EVENT_TIME_FORMATTER),
                sanitizeSubject(order.getOrderCode())
        );
    }

    public static String body(Order order, Event event, List<Ticket> tickets) {
        return isEnglish(order) ? englishBody(order, event, tickets) : vietnameseBody(order, event, tickets);
    }

    private static String vietnameseBody(Order order, Event event, List<Ticket> tickets) {
        StringBuilder ticketItems = new StringBuilder();
        tickets.forEach(ticket -> ticketItems.append("""
                <div style="margin-top:16px;padding:16px;border:1px solid #e5e7eb;border-radius:8px;">
                  <div style="margin-bottom:8px;font-weight:600;">Vé #%s</div>
                  <div style="margin-bottom:6px;color:#6b7280;font-size:13px;">Mã QR</div>
                  <div style="padding:10px;background:#f3f4f6;border-radius:6px;font-family:monospace;font-size:12px;overflow-wrap:anywhere;word-break:break-all;">%s</div>
                </div>
                """.formatted(ticket.getId(), escape(ticket.getQrCode()))));

        return """
                <!doctype html>
                <html lang="vi">
                <body style="margin:0;background:#f3f4f6;font-family:Arial,sans-serif;color:#111827;">
                  <div style="max-width:640px;margin:0 auto;padding:24px;">
                    <div style="padding:24px;background:#ffffff;border-radius:12px;">
                      <h2 style="margin:0 0 20px;">Vé tham dự sự kiện</h2>
                      <p style="margin:8px 0;"><strong>Sự kiện:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>Thời gian bắt đầu:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>Mã đơn hàng:</strong> %s</p>
                      %s
                      <p style="margin:20px 0 0;color:#6b7280;font-size:13px;">Vui lòng giữ kín mã QR và xuất trình khi check-in.</p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(
                escape(event.getTitle()),
                event.getStartTime().format(EVENT_TIME_FORMATTER),
                escape(order.getOrderCode()),
                ticketItems
        );
    }

    private static String englishBody(Order order, Event event, List<Ticket> tickets) {
        StringBuilder ticketItems = new StringBuilder();
        tickets.forEach(ticket -> ticketItems.append("""
                <div style="margin-top:16px;padding:16px;border:1px solid #e5e7eb;border-radius:8px;">
                  <div style="margin-bottom:8px;font-weight:600;">Ticket #%s</div>
                  <div style="margin-bottom:6px;color:#6b7280;font-size:13px;">QR code</div>
                  <div style="padding:10px;background:#f3f4f6;border-radius:6px;font-family:monospace;font-size:12px;overflow-wrap:anywhere;word-break:break-all;">%s</div>
                </div>
                """.formatted(ticket.getId(), escape(ticket.getQrCode()))));

        return """
                <!doctype html>
                <html lang="en">
                <body style="margin:0;background:#f3f4f6;font-family:Arial,sans-serif;color:#111827;">
                  <div style="max-width:640px;margin:0 auto;padding:24px;">
                    <div style="padding:24px;background:#ffffff;border-radius:12px;">
                      <h2 style="margin:0 0 20px;">Your event tickets</h2>
                      <p style="margin:8px 0;"><strong>Event:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>Start time:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>Order code:</strong> %s</p>
                      %s
                      <p style="margin:20px 0 0;color:#6b7280;font-size:13px;">Keep your QR code private and present it at check-in.</p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(
                escape(event.getTitle()),
                event.getStartTime().format(EVENT_TIME_FORMATTER),
                escape(order.getOrderCode()),
                ticketItems
        );
    }

    private static boolean isEnglish(Order order) {
        return order.getLanguage() != null && order.getLanguage().equalsIgnoreCase("en");
    }

    private static String escape(Object value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value.toString());
    }

    private static String sanitizeSubject(String value) {
        return value == null ? "" : value.replace('\r', ' ').replace('\n', ' ').trim();
    }
}
