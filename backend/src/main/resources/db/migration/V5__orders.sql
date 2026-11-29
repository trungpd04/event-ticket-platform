-- Orders domain: customer orders and immutable line-item snapshots.

CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    promotion_id BIGINT REFERENCES promotions(id) ON DELETE SET NULL,
    promotion_discount_percent DECIMAL(5,2),
    promotion_max_discount BIGINT,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_PAYMENT',
    total_ticket_amount BIGINT NOT NULL DEFAULT 0,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    platform_fee BIGINT NOT NULL DEFAULT 0,
    platform_service_fee BIGINT NOT NULL DEFAULT 0,
    platform_processing_fee BIGINT NOT NULL DEFAULT 0,
    commission_fee BIGINT NOT NULL DEFAULT 0,
    final_amount BIGINT NOT NULL DEFAULT 0,
    paid_at TIMESTAMP,
    expired_at TIMESTAMP,
    payment_code VARCHAR(50) UNIQUE,
    payment_provider VARCHAR(50),
    payment_transaction_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_orders_status CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT chk_orders_platform_service_fee CHECK (platform_service_fee >= 0),
    CONSTRAINT chk_orders_platform_processing_fee CHECK (platform_processing_fee >= 0)
);

CREATE INDEX idx_orders_customer_id ON orders(customer_id);
CREATE INDEX idx_orders_event_id ON orders(event_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_expired_at ON orders(expired_at);
CREATE INDEX idx_orders_payment_code ON orders(payment_code);
CREATE INDEX idx_orders_event_status ON orders(event_id, status);

CREATE TABLE order_details (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    ticket_type_id BIGINT NOT NULL REFERENCES ticket_types(id),
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    subtotal BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_order_details_order_id ON order_details(order_id);

ALTER TABLE tickets
    ADD CONSTRAINT fk_tickets_order_detail
    FOREIGN KEY (order_detail_id) REFERENCES order_details(id) ON DELETE SET NULL;
