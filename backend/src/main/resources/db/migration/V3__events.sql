-- Events domain: events, promotions, favorites, settings and payout bank information.

CREATE TABLE events (
    id BIGSERIAL PRIMARY KEY,
    organizer_id BIGINT NOT NULL REFERENCES users(id),
    fee_policy_id BIGINT NOT NULL REFERENCES fee_policies(id),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    location VARCHAR(255),
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    cover_image_url VARCHAR(500),
    category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL,
    province_id BIGINT REFERENCES provinces(id) ON DELETE SET NULL,
    ward_id BIGINT REFERENCES wards(id) ON DELETE SET NULL,
    ticket_sale_start_time TIMESTAMP,
    ticket_sale_end_time TIMESTAMP,
    organizer_commission_rate_snapshot DECIMAL(5,4),
    customer_fee_rate_snapshot DECIMAL(5,4),
    customer_flat_fee_snapshot BIGINT,
    secret_key VARCHAR(64),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_events_status CHECK (
        status IN ('PENDING', 'PENDING_REVIEW', 'PUBLISHED', 'ONGOING', 'CLOSED')
    )
);

CREATE INDEX idx_events_status ON events(status);
CREATE INDEX idx_events_start_time ON events(start_time);
CREATE INDEX idx_events_category_id ON events(category_id);
CREATE INDEX idx_events_province_id ON events(province_id);
CREATE INDEX idx_events_ward_id ON events(ward_id);
CREATE INDEX idx_events_ticket_sale ON events(ticket_sale_start_time, ticket_sale_end_time);
CREATE INDEX idx_events_time_filter ON events(start_time, end_time, status);

CREATE TABLE promotions (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    discount_percent DECIMAL(5,2) NOT NULL,
    max_discount BIGINT NOT NULL DEFAULT 0,
    usage_limit INT NOT NULL DEFAULT 0,
    used_count INT NOT NULL DEFAULT 0,
    valid_from TIMESTAMP NOT NULL,
    valid_until TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_promotions_event_code UNIQUE(event_id, code)
);

CREATE INDEX idx_promotions_event_id ON promotions(event_id);

CREATE TABLE favorites (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    event_id BIGINT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_favorites_customer_event UNIQUE(customer_id, event_id)
);

CREATE INDEX idx_favorites_customer_id ON favorites(customer_id);
CREATE INDEX idx_favorites_event_id ON favorites(event_id);

CREATE TABLE event_settings (
    event_id BIGINT PRIMARY KEY REFERENCES events(id) ON DELETE CASCADE,
    refund_policy TEXT,
    age_restriction VARCHAR(50),
    tags TEXT[],
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE event_payout_infos (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL UNIQUE REFERENCES events(id) ON DELETE CASCADE,
    bank_name VARCHAR(255),
    account_number VARCHAR(50),
    account_holder VARCHAR(255),
    branch VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_event_payout_infos_event_id ON event_payout_infos(event_id);
