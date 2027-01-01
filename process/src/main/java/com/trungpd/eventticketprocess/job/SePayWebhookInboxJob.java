package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.service.WebhookInboxProcessService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler entry point for the webhook inbox worker. Delegates to
 * {@link WebhookInboxProcessService}; any unexpected failure is logged so the
 * scheduler keeps running on the next tick.
 */
@Component
public class SePayWebhookInboxJob {

    private static final Logger log = LoggerFactory.getLogger(SePayWebhookInboxJob.class);

    private final WebhookInboxProcessService processService;

    public SePayWebhookInboxJob(WebhookInboxProcessService processService) {
        this.processService = processService;
    }

    @Scheduled(fixedDelay = 1000L)
    public void run() {
        try {
            processService.runTick();
        } catch (Exception e) {
            log.error("SePay webhook inbox job failed", e);
        }
    }
}
