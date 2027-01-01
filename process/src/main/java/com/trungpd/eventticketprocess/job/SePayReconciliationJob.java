package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.service.SePayReconciliationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled trigger for SePay reconciliation. Wakes every 60s but only executes the actual pull
 * once RECONCILIATION_INTERVAL_MS (from option set, default 5 min) has elapsed.
 */
@Component
public class SePayReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(SePayReconciliationJob.class);

    private final SePayReconciliationService reconciliationService;
    private volatile long lastRunAtEpochMs = 0L;

    public SePayReconciliationJob(SePayReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(fixedDelay = 60_000L)
    public void run() {
        try {
            long intervalMs = reconciliationService.getIntervalMs();
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastRunAtEpochMs < intervalMs) {
                return;
            }
            lastRunAtEpochMs = nowMs;
            reconciliationService.reconcileNow();
        } catch (Exception e) {
            log.error("SePay reconciliation job failed", e);
        }
    }
}
