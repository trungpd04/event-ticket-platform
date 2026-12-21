package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "event_id")
    private Long eventId;
    @Column(name = "promotion_id")
    private Long promotionId;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    @Column(name = "expired_at")
    private LocalDateTime expiredAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getPromotionId() { return promotionId; }
}
