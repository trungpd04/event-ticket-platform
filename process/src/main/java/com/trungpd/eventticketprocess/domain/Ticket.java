package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "ticket_type_id")
    private Long ticketTypeId;
    @Column(name = "event_id")
    private Long eventId;
    @Enumerated(EnumType.STRING)
    private TicketStatus status;
    @Column(name = "reserved_until")
    private LocalDateTime reservedUntil;
    @Column(name = "order_detail_id")
    private Long orderDetailId;
    @Column(name = "qr_code")
    private String qrCode;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getTicketTypeId() { return ticketTypeId; }
    public Long getEventId() { return eventId; }
    public Long getOrderDetailId() { return orderDetailId; }
    public String getQrCode() { return qrCode; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }
}
