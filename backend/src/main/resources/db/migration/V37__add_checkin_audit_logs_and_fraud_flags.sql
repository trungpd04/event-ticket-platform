-- Check-in audit trail: every scan attempt (successful or not) is recorded so organizers
-- can detect ticket reuse, screenshots shared between people, and brute-force attempts.
CREATE TABLE IF NOT EXISTS checkin_logs (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT,
    event_id BIGINT,
    checker_id BIGINT,
    result VARCHAR(32),
    detail VARCHAR(512),
    ip_address VARCHAR(64),
    user_agent VARCHAR(512),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_checkin_logs_event_created ON checkin_logs (event_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_checkin_logs_ticket ON checkin_logs (ticket_id);
CREATE INDEX IF NOT EXISTS idx_checkin_logs_checker_created ON checkin_logs (checker_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_checkin_logs_result ON checkin_logs (result);

-- Per-ticket scan statistics used to flag suspicious tickets (e.g. a QR scanned many times).
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS scan_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS first_scanned_at TIMESTAMP;
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS flagged BOOLEAN NOT NULL DEFAULT FALSE;
