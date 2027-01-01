package com.trungpd.eventticketprocess.support;

import com.trungpd.eventticketprocess.domain.Event;
import com.trungpd.eventticketprocess.domain.Order;
import com.trungpd.eventticketprocess.domain.Ticket;

import java.time.format.DateTimeFormatter;
import java.util.List;

public final class TicketEmailContent {

    private static final DateTimeFormatter EVENT_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private TicketEmailContent() {}

    public static String subject(Order order, Event event) {
        String pattern = isEnglish(order) ? "Event tickets: %s - %s - %s" : "Vé sự kiện: %s - %s - %s";
        return pattern.formatted(
                sanitizeSubject(event.getTitle()),
                event.getStartTime().format(EVENT_TIME_FORMATTER),
                sanitizeSubject(order.getOrderCode()));
    }

    public static String body(Order order, Event event, List<Ticket> tickets) {
        StringBuilder ticketItems = new StringBuilder();
        boolean en = isEnglish(order);
        tickets.forEach(ticket -> ticketItems.append("""
                <div style="margin-top:16px;padding:16px;border:1px solid #e5e7eb;border-radius:8px;">
                  <div style="margin-bottom:8px;font-weight:600;">%s #%s</div>
                  <div style="margin-bottom:6px;color:#6b7280;font-size:13px;">%s</div>
                  <div style="padding:10px;background:#f3f4f6;border-radius:6px;font-family:monospace;font-size:12px;overflow-wrap:anywhere;word-break:break-all;">%s</div>
                </div>
                """.formatted(en ? "Ticket" : "Vé", ticket.getId(),
                en ? "QR code" : "Mã QR", escape(ticket.getQrCode()))));

        String heading = en ? "Your event tickets" : "Vé tham dự sự kiện";
        String eventLabel = en ? "Event" : "Sự kiện";
        String timeLabel = en ? "Start time" : "Thời gian bắt đầu";
        String orderLabel = en ? "Order code" : "Mã đơn hàng";
        String footer = en
                ? "Keep your QR code private and present it at check-in."
                : "Vui lòng giữ kín mã QR và xuất trình khi check-in.";

        return """
                <!doctype html>
                <html lang="%s">
                <body style="margin:0;background:#f3f4f6;font-family:Arial,sans-serif;color:#111827;">
                  <div style="max-width:640px;margin:0 auto;padding:24px;">
                    <div style="padding:24px;background:#ffffff;border-radius:12px;">
                      <h2 style="margin:0 0 20px;">%s</h2>
                      <p style="margin:8px 0;"><strong>%s:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>%s:</strong> %s</p>
                      <p style="margin:8px 0;"><strong>%s:</strong> %s</p>
                      %s
                      <p style="margin:20px 0 0;color:#6b7280;font-size:13px;">%s</p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(en ? "en" : "vi", heading,
                eventLabel, escape(event.getTitle()),
                timeLabel, event.getStartTime().format(EVENT_TIME_FORMATTER),
                orderLabel, escape(order.getOrderCode()),
                ticketItems, footer);
    }

    private static boolean isEnglish(Order order) {
        return order.getLanguage() != null && order.getLanguage().equalsIgnoreCase("en");
    }

    private static String escape(Object value) {
        String text = value == null ? "" : value.toString();
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String sanitizeSubject(String value) {
        return value == null ? "" : value.replace('\r', ' ').replace('\n', ' ').trim();
    }
}
