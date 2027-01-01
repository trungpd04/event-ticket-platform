package com.trungpd.eventticketplatform.finance.payment.webhook;

import com.trungpd.eventticketplatform.finance.payment.PaymentProviderType;
import com.trungpd.eventticketplatform.finance.payment.repository.WebhookInboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lightweight write-only service used by the API process to enqueue incoming webhooks.
 * Reading and processing of the inbox queue is owned by the {@code process} project.
 */
@Service
@RequiredArgsConstructor
public class WebhookInboxService {

    private final WebhookInboxRepository repository;

    /**
     * Inserts a new PENDING inbox entry, ignoring rows that already exist for the same provider and
     * external transaction id. Runs in a short transaction so a DB outage rolls back cleanly and
     * returns HTTP 500 to SePay.
     *
     * @return true if a new row was inserted, false if it was already queued/processed.
     */
    @Transactional
    public boolean ingest(String externalTransactionId, String rawPayload) {
        return repository.insertIgnore(externalTransactionId, PaymentProviderType.SEPAY.name(), rawPayload) > 0;
    }
}
