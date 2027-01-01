package com.trungpd.eventticketprocess.service;

import com.trungpd.eventticketprocess.domain.WebhookInbox;
import com.trungpd.eventticketprocess.support.WebhookConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestrates background processing of queued webhook inbox records.
 * <p>
 * Poll interval, batch size and max retries come from the WEBHOOK_CONFIG option set (with defaults).
 * Each inbox row is claimed atomically in its own short transaction before business processing runs
 * in a separate transactional service ({@link SePayWebhookPaymentService}) so a single failing row
 * never rolls back other rows in the batch.
 */
@Service
public class WebhookInboxProcessService {

    private static final Logger log = LoggerFactory.getLogger(WebhookInboxProcessService.class);
    private static final long MIN_POLL_INTERVAL_MS = 1_000L;

    private final WebhookInboxQueueService queueService;
    private final SePayWebhookPaymentService paymentService;
    private final WebhookConfigReader configReader;

    private volatile long lastRunAtEpochMs = 0L;

    public WebhookInboxProcessService(WebhookInboxQueueService queueService,
                                     SePayWebhookPaymentService paymentService,
                                     WebhookConfigReader configReader) {
        this.queueService = queueService;
        this.paymentService = paymentService;
        this.configReader = configReader;
    }

    /**
     * Invoked every second by the scheduled job, but only runs a real polling cycle once at least
     * pollIntervalMs (from option set) has elapsed since the last cycle.
     */
    public void runTick() {
        long pollIntervalMs = getPollIntervalMs();
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastRunAtEpochMs < pollIntervalMs) {
            return;
        }
        lastRunAtEpochMs = nowMs;

        int maxRetries = Math.max(1, configReader.getInt(
                WebhookConfigReader.KEY_MAX_RETRIES, WebhookConfigReader.DEFAULT_MAX_RETRIES));
        int batchSize = Math.max(1, configReader.getInt(
                WebhookConfigReader.KEY_BATCH_SIZE, WebhookConfigReader.DEFAULT_BATCH_SIZE));

        queueService.recoverStaleProcessing();
        List<WebhookInbox> batch = queueService.findReady(batchSize);
        for (WebhookInbox item : batch) {
            processOne(item, maxRetries);
        }
    }

    private long getPollIntervalMs() {
        long configured = configReader.getLong(
                WebhookConfigReader.KEY_POLL_INTERVAL_MS, WebhookConfigReader.DEFAULT_POLL_INTERVAL_MS);
        return Math.max(MIN_POLL_INTERVAL_MS, configured);
    }

    /** Claims one row atomically (multi-instance safe), then processes, retries or marks FAILED. */
    private void processOne(WebhookInbox item, int maxRetries) {
        if (!queueService.claim(item.getId())) {
            return;
        }
        try {
            SePayWebhookPaymentService.ProcessResult result = paymentService.process(item.getRawPayload());
            if (result.success()) {
                queueService.markProcessed(item.getId());
            } else {
                queueService.markFailed(item.getId(), result.message());
                log.warn("Webhook inbox {} failed permanently: {}", item.getId(), result.message());
            }
        } catch (Exception e) {
            log.warn("Webhook inbox {} processing failed (will retry): {}", item.getId(), e.getMessage());
            try {
                queueService.scheduleRetry(item.getId(), item.getRetryCount() == null ? 0 : item.getRetryCount(), maxRetries, e.getMessage());
            } catch (Exception inner) {
                log.error("Unable to record retry for webhook inbox {}", item.getId(), inner);
            }
        }
    }
}
