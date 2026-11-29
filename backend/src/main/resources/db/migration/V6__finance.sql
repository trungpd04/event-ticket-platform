-- Finance domain: incoming payment records, organizer payouts and reconciliation audit.

CREATE TABLE payment_transactions (
    id BIGSERIAL PRIMARY KEY,
    external_transaction_id VARCHAR(100) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    amount BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL,
    raw_payload TEXT NOT NULL,
    order_id BIGINT,
    payment_code VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_payment_transactions_external_provider UNIQUE (external_transaction_id, provider)
);

CREATE INDEX idx_payment_transactions_order_id ON payment_transactions(order_id);
CREATE INDEX idx_payment_transactions_payment_code ON payment_transactions(payment_code);

CREATE TABLE payout_requests (
    id BIGSERIAL PRIMARY KEY,
    organizer_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    request_code VARCHAR(50) NOT NULL UNIQUE,
    gross_ticket_amount BIGINT NOT NULL DEFAULT 0,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    gross_revenue BIGINT NOT NULL DEFAULT 0,
    platform_fee BIGINT NOT NULL DEFAULT 0,
    commission_fee BIGINT NOT NULL DEFAULT 0,
    net_revenue BIGINT NOT NULL DEFAULT 0,
    approved_net_amount BIGINT,
    order_count INT NOT NULL DEFAULT 0,
    event_end_time_snapshot TIMESTAMP,
    hold_until TIMESTAMP,
    bank_name VARCHAR(255),
    account_number VARCHAR(50),
    account_holder VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    note VARCHAR(500),
    rejection_reason VARCHAR(500),
    approved_by BIGINT REFERENCES users(id),
    approved_at TIMESTAMP,
    initiated_by BIGINT REFERENCES users(id),
    initiated_at TIMESTAMP,
    paid_at TIMESTAMP,
    failed_at TIMESTAMP,
    failure_reason VARCHAR(500),
    reconciled_by BIGINT REFERENCES users(id),
    reconciled_at TIMESTAMP,
    source_bank_code VARCHAR(30),
    proof_file_id BIGINT REFERENCES files(id),
    transaction_ref VARCHAR(255),
    idempotency_key VARCHAR(100),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_payout_requests_status CHECK (
        status IN ('PENDING', 'APPROVED', 'PROCESSING', 'FAILED', 'REJECTED', 'PAID', 'CANCELLED')
    )
);

CREATE INDEX idx_payout_requests_organizer_id ON payout_requests(organizer_id);
CREATE INDEX idx_payout_requests_status ON payout_requests(status);
CREATE INDEX idx_payout_requests_event ON payout_requests(event_id);
CREATE INDEX idx_payout_requests_created_at ON payout_requests(created_at);
CREATE UNIQUE INDEX uq_payout_requests_idempotency_key
    ON payout_requests(idempotency_key) WHERE idempotency_key IS NOT NULL;
CREATE UNIQUE INDEX uq_payout_active_per_event
    ON payout_requests(event_id)
    WHERE status IN ('PENDING', 'APPROVED', 'PROCESSING', 'FAILED');
CREATE UNIQUE INDEX uq_payout_requests_transaction_ref
    ON payout_requests(transaction_ref)
    WHERE transaction_ref IS NOT NULL AND status IN ('PROCESSING', 'PAID');

CREATE TABLE payout_adjustments (
    id BIGSERIAL PRIMARY KEY,
    payout_id BIGINT NOT NULL REFERENCES payout_requests(id) ON DELETE CASCADE,
    type VARCHAR(30) NOT NULL,
    amount BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_payout_adjustments_amount CHECK (amount > 0),
    CONSTRAINT chk_payout_adjustments_type CHECK (type IN ('REFUND', 'RESERVE', 'MANUAL_CREDIT'))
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

INSERT INTO option_sets (code, name, description, status)
VALUES ('PAYOUT_CONFIG', 'Cấu hình thanh toán đối tác', 'Cấu hình thời gian chờ payout', 'ACTIVE');

INSERT INTO option_set_values (option_set_id, code, name, value, sort_order, status)
VALUES (
    (SELECT id FROM option_sets WHERE code = 'PAYOUT_CONFIG'),
    'HOLD_DAYS', 'Số ngày chờ trước khi cho phép yêu cầu thanh toán', '14', 1, 'ACTIVE'
);
