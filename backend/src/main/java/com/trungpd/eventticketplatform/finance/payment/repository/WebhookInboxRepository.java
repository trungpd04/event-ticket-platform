package com.trungpd.eventticketplatform.finance.payment.repository;

import com.trungpd.eventticketplatform.finance.payment.entity.WebhookInbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WebhookInboxRepository extends JpaRepository<WebhookInbox, Long> {

    /**
     * Atomic insert-if-absent using PostgreSQL ON CONFLICT to avoid race conditions when
     * duplicate webhook deliveries arrive concurrently.
     */
    @Modifying
    @Query(value = """
            INSERT INTO webhook_inbox (external_transaction_id, provider, raw_payload, status, retry_count, next_retry_at, created_at, updated_at)
            VALUES (:externalTransactionId, :provider, :rawPayload, 'PENDING', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (provider, external_transaction_id) DO NOTHING
            """, nativeQuery = true)
    int insertIgnore(@Param("externalTransactionId") String externalTransactionId,
                     @Param("provider") String provider,
                     @Param("rawPayload") String rawPayload);
}
