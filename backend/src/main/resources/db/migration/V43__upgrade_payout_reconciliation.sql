ALTER TABLE payout_requests
    ADD COLUMN initiated_by BIGINT REFERENCES users(id),
    ADD COLUMN initiated_at TIMESTAMP,
    ADD COLUMN failed_at TIMESTAMP,
    ADD COLUMN failure_reason VARCHAR(500),
    ADD COLUMN reconciled_by BIGINT REFERENCES users(id),
    ADD COLUMN reconciled_at TIMESTAMP,
    ADD COLUMN source_bank_code VARCHAR(30);

DROP INDEX IF EXISTS uq_payout_active_per_event;
CREATE UNIQUE INDEX uq_payout_active_per_event
    ON payout_requests(event_id)
    WHERE event_id IS NOT NULL AND status IN ('PENDING', 'APPROVED', 'PROCESSING', 'FAILED');

DROP INDEX IF EXISTS uq_payout_requests_transaction_ref_paid;
CREATE UNIQUE INDEX uq_payout_requests_transaction_ref
    ON payout_requests(transaction_ref)
    WHERE transaction_ref IS NOT NULL AND status IN ('PROCESSING', 'PAID');

CREATE TABLE payout_adjustments (
    id BIGSERIAL PRIMARY KEY,
    payout_id BIGINT NOT NULL REFERENCES payout_requests(id) ON DELETE CASCADE,
    type VARCHAR(30) NOT NULL,
    amount BIGINT NOT NULL CHECK (amount > 0),
    reason VARCHAR(500) NOT NULL,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payout_adjustments_payout ON payout_adjustments(payout_id);

CREATE TABLE payout_status_history (
    id BIGSERIAL PRIMARY KEY,
    payout_id BIGINT NOT NULL REFERENCES payout_requests(id) ON DELETE CASCADE,
    from_status VARCHAR(20),
    to_status VARCHAR(20) NOT NULL,
    actor_id BIGINT NOT NULL REFERENCES users(id),
    reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payout_status_history_payout ON payout_status_history(payout_id, created_at);

INSERT INTO payout_status_history (payout_id, from_status, to_status, actor_id, reason, created_at, updated_at)
SELECT id, NULL, status, organizer_id, 'Migrated payout state',
       COALESCE(created_at, CURRENT_TIMESTAMP), COALESCE(updated_at, created_at, CURRENT_TIMESTAMP)
FROM payout_requests;
