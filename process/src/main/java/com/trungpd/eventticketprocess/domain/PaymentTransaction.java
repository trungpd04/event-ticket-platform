package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "external_transaction_id")
    private String externalTransactionId;
    private String provider;
    private Long amount;
    private String status;
    @Column(name = "raw_payload")
    private String rawPayload;
    @Column(name = "order_id")
    private Long orderId;
    @Column(name = "payment_code")
    private String paymentCode;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public PaymentTransaction() {}

    public PaymentTransaction(String externalTransactionId, String provider, Long amount, String status, String rawPayload) {
        this.externalTransactionId = externalTransactionId;
        this.provider = provider;
        this.amount = amount;
        this.status = status;
        this.rawPayload = rawPayload;
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public void setPaymentCode(String paymentCode) { this.paymentCode = paymentCode; }
}
