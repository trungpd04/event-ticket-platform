package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "webhook_inbox")
public class WebhookInbox {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_RETRY = "RETRY";
    public static final String STATUS_PROCESSED = "PROCESSED";
    public static final String STATUS_FAILED = "FAILED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "external_transaction_id")
    private String externalTransactionId;
    private String provider;
    @Column(name = "raw_payload")
    private String rawPayload;
    private String status;
    @Column(name = "retry_count")
    private Integer retryCount;
    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;
    @Column(name = "last_error")
    private String lastError;
    @Column(name = "processed_at")
    private LocalDateTime processedAt;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public String getRawPayload() { return rawPayload; }
    public String getStatus() { return status; }
    public Integer getRetryCount() { return retryCount; }
    public LocalDateTime getNextRetryAt() { return nextRetryAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
