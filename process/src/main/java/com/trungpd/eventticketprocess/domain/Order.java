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
    @Column(name = "customer_id")
    private Long customerId;
    @Column(name = "order_code")
    private String orderCode;
    @Column(name = "final_amount")
    private Long finalAmount;
    @Column(name = "payment_code")
    private String paymentCode;
    private String language;
    @Column(name = "paid_at")
    private LocalDateTime paidAt;
    @Column(name = "payment_transaction_id")
    private Long paymentTransactionId;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getPromotionId() { return promotionId; }
    public OrderStatus getStatus() { return status; }
    public LocalDateTime getExpiredAt() { return expiredAt; }
    public Long getCustomerId() { return customerId; }
    public String getOrderCode() { return orderCode; }
    public Long getFinalAmount() { return finalAmount; }
    public String getLanguage() { return language; }
}
