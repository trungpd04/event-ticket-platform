package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @Column(name = "start_time")
    private LocalDateTime startTime;
    @Column(name = "end_time")
    private LocalDateTime endTime;
    @Column(name = "ticket_sale_start_time")
    private LocalDateTime ticketSaleStartTime;
    @Column(name = "secret_key")
    private String secretKey;
    @Enumerated(EnumType.STRING)
    private EventStatus status;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDateTime getEndTime() { return endTime; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getTicketSaleStartTime() { return ticketSaleStartTime; }
    public String getSecretKey() { return secretKey; }
}
