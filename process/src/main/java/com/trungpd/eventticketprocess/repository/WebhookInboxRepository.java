package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.WebhookInbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface WebhookInboxRepository extends JpaRepository<WebhookInbox, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO webhook_inbox (external_transaction_id, provider, raw_payload, status, retry_count, next_retry_at, created_at, updated_at)
            VALUES (:externalTransactionId, :provider, :rawPayload, 'PENDING', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (provider, external_transaction_id) DO NOTHING
            """, nativeQuery = true)
    int insertIgnore(@Param("externalTransactionId") String externalTransactionId,
                     @Param("provider") String provider,
                     @Param("rawPayload") String rawPayload);

    List<WebhookInbox> findByStatusInAndNextRetryAtLessThanEqualOrderByCreatedAtAsc(
            Collection<String> statuses, LocalDateTime now, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WebhookInbox w SET w.status = 'PROCESSING', w.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE w.id = :id AND w.status IN ('PENDING', 'RETRY')")
    int claim(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WebhookInbox w SET w.status = 'PENDING', w.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE w.status = 'PROCESSING' AND w.updatedAt < :threshold")
    int recoverStaleProcessing(@Param("threshold") LocalDateTime threshold);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WebhookInbox w SET w.status = :status, w.processedAt = :processedAt, w.lastError = :error, " +
            "w.updatedAt = CURRENT_TIMESTAMP WHERE w.id = :id")
    int markFinished(@Param("id") Long id, @Param("status") String status,
                     @Param("processedAt") LocalDateTime processedAt, @Param("error") String error);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WebhookInbox w SET w.retryCount = :retryCount, w.status = :status, " +
            "w.nextRetryAt = :nextRetryAt, w.lastError = :error, w.updatedAt = CURRENT_TIMESTAMP WHERE w.id = :id")
    int markRetried(@Param("id") Long id, @Param("retryCount") int retryCount, @Param("status") String status,
                    @Param("nextRetryAt") LocalDateTime nextRetryAt, @Param("error") String error);
}
