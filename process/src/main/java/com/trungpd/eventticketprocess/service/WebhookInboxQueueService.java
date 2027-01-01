package com.trungpd.eventticketprocess.service;

import com.trungpd.eventticketprocess.domain.WebhookInbox;
import com.trungpd.eventticketprocess.repository.WebhookInboxRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Short-transaction queue state operations for webhook_inbox. Kept separate from business processing
 * so claiming and retry-scheduling commit independently of payment transaction rollbacks.
 */
@Service
public class WebhookInboxQueueService {

    private final WebhookInboxRepository repository;

    public WebhookInboxQueueService(WebhookInboxRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<WebhookInbox> findReady(int batchSize) {
        return repository.findByStatusInAndNextRetryAtLessThanEqualOrderByCreatedAtAsc(
                List.of(WebhookInbox.STATUS_PENDING, WebhookInbox.STATUS_RETRY),
                LocalDateTime.now(), PageRequest.of(0, Math.max(1, batchSize)));
    }

    @Transactional
    public boolean enqueueIgnore(String externalTransactionId, String rawPayload) {
        return repository.insertIgnore(externalTransactionId, "SEPAY", rawPayload) > 0;
    }

    @Transactional
    public boolean claim(Long id) {
        return repository.claim(id) > 0;
    }

    @Transactional
    public void recoverStaleProcessing() {
        repository.recoverStaleProcessing(LocalDateTime.now().minusMinutes(5));
    }

    @Transactional
    public void markProcessed(Long id) {
        repository.markFinished(id, WebhookInbox.STATUS_PROCESSED, LocalDateTime.now(), null);
    }

    @Transactional
    public void markFailed(Long id, String error) {
        repository.markFinished(id, WebhookInbox.STATUS_FAILED, null, truncate(error));
    }

    /**
     * Increments retry counter and schedules the next attempt with exponential backoff
     * (5s, 10s, 20s ... capped at 300s). Once attempts >= maxRetries, moves to terminal FAILED.
     */
    @Transactional
    public void scheduleRetry(Long id, int currentRetryCount, int maxRetries, String error) {
        int attempt = currentRetryCount + 1;
        if (attempt >= maxRetries) {
            markFailed(id, error);
            return;
        }
        long backoffSeconds = Math.min(300, 5L * (1L << Math.min(attempt - 1, 6)));
        repository.markRetried(id, attempt, WebhookInbox.STATUS_RETRY,
                LocalDateTime.now().plusSeconds(backoffSeconds), truncate(error));
    }

    private String truncate(String error) {
        String message = error == null ? "Unknown error" : error;
        return message.substring(0, Math.min(message.length(), 1000));
    }
}
