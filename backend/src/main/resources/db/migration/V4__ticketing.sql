-- Ticketing domain: ticket inventory and ticket instances.

CREATE TABLE ticket_types (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price BIGINT NOT NULL,
    total_quantity INT NOT NULL,
    available_quantity INT NOT NULL,
    min_per_order INT NOT NULL DEFAULT 1,
    max_per_order INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_ticket_types_price CHECK (price >= 0),
    CONSTRAINT chk_ticket_types_quantity CHECK (
        total_quantity >= 0 AND available_quantity >= 0 AND available_quantity <= total_quantity
    ),
    CONSTRAINT chk_ticket_types_order_limit CHECK (
        min_per_order > 0 AND max_per_order >= min_per_order
    )
);

CREATE INDEX idx_ticket_types_event_id ON ticket_types(event_id);

CREATE TABLE tickets (
    id BIGSERIAL PRIMARY KEY,
    ticket_type_id BIGINT NOT NULL REFERENCES ticket_types(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    reserved_until TIMESTAMP,
    order_detail_id BIGINT,
    qr_code VARCHAR(1024),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_tickets_status CHECK (status IN ('AVAILABLE', 'RESERVED', 'PAID', 'USED'))
);

CREATE INDEX idx_tickets_ticket_type_id_status ON tickets(ticket_type_id, status, reserved_until);
CREATE INDEX idx_tickets_event_id ON tickets(event_id);
CREATE INDEX idx_tickets_order_detail_id ON tickets(order_detail_id);
