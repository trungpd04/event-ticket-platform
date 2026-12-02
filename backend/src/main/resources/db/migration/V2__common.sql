-- Common/reference domain: fees, locations, categories, files and runtime configuration.

CREATE TABLE fee_policies (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    organizer_commission_rate DECIMAL(5,4) NOT NULL DEFAULT 0,
    customer_fee_rate DECIMAL(5,4) NOT NULL DEFAULT 0,
    customer_flat_fee BIGINT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_fee_policies_single_default
    ON fee_policies(is_default) WHERE is_default = TRUE;

INSERT INTO fee_policies
    (name, organizer_commission_rate, customer_fee_rate, customer_flat_fee, is_active, is_default)
VALUES ('Gói cơ bản', 0.1, 0.03, 5000, TRUE, TRUE);

CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) UNIQUE,
    icon_url VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_categories_active ON categories(is_active);

INSERT INTO categories (name, slug, icon_url, is_active) VALUES
    ('Thể thao', 'the-thao', NULL, TRUE),
    ('Ca nhạc', 'ca-nhac', NULL, TRUE),
    ('Kịch', 'kich', NULL, TRUE),
    ('Hội thảo', 'hoi-thao', NULL, TRUE),
    ('Triển lãm', 'trien-lam', NULL, TRUE),
    ('Khác', 'khac', NULL, TRUE);

CREATE TABLE provinces (
    id BIGSERIAL PRIMARY KEY,
    province_code VARCHAR(2) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    short_name VARCHAR(255) NOT NULL,
    code VARCHAR(5) NOT NULL,
    place_type VARCHAR(255) NOT NULL,
    country_code VARCHAR(10) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_provinces_country_code ON provinces(country_code);

CREATE TABLE wards (
    id BIGSERIAL PRIMARY KEY,
    ward_code VARCHAR(6) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    province_code VARCHAR(6) NOT NULL REFERENCES provinces(province_code) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_wards_province_code ON wards(province_code);

CREATE TABLE files (
    id BIGSERIAL PRIMARY KEY,
    url VARCHAR(500) NOT NULL,
    public_id VARCHAR(255),
    platform_type VARCHAR(50) NOT NULL,
    file_type INT NOT NULL,
    content_type VARCHAR(100),
    size_bytes BIGINT,
    width INT,
    height INT,
    uploaded_by VARCHAR(255),
    reference_id BIGINT,
    reference_type VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE option_sets (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE option_set_values (
    id BIGSERIAL PRIMARY KEY,
    option_set_id BIGINT NOT NULL REFERENCES option_sets(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    value VARCHAR(500),
    color VARCHAR(20),
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_option_set_value_code UNIQUE (option_set_id, code)
);

CREATE INDEX idx_option_set_values_option_set_id ON option_set_values(option_set_id);
CREATE INDEX idx_option_set_values_code ON option_set_values(code);

INSERT INTO option_sets (code, name, description) VALUES
    ('EVENT_STATUS', 'Trạng thái sự kiện', 'Các trạng thái sự kiện dùng trong admin'),
    ('RESERVATION_CONFIG', 'Cấu hình giữ vé', 'Các cấu hình áp dụng cho luồng giữ vé'),
    ('PAYMENT_CONFIG', 'Cấu hình thanh toán', 'Các cấu hình áp dụng cho luồng thanh toán'),
    ('PAYMENT_METHODS', 'Phương thức thanh toán', 'Danh sách phương thức thanh toán được hỗ trợ');

INSERT INTO option_set_values (option_set_id, code, name, value, color, sort_order) VALUES
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PENDING_REVIEW', 'Chờ duyệt', 'PENDING_REVIEW', '#FF9800', 1),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PENDING', 'Bản nháp', 'PENDING', '#9E9E9E', 2),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PUBLISHED', 'Đã publish', 'PUBLISHED', '#4CAF50', 3),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'ONGOING', 'Đang diễn ra', 'ONGOING', '#2196F3', 4),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'CLOSED', 'Đã đóng', 'CLOSED', '#F44336', 5),
    ((SELECT id FROM option_sets WHERE code = 'RESERVATION_CONFIG'), 'RESERVATION_MINUTES', 'Số phút giữ vé', '5', NULL, 1),
    ((SELECT id FROM option_sets WHERE code = 'PAYMENT_CONFIG'), 'MAX_POLL_COUNT', 'Số lần poll tối đa', '300', NULL, 1),
    ((SELECT id FROM option_sets WHERE code = 'PAYMENT_CONFIG'), 'FREQUENCE_CALL_API_POLL', 'Tần suất poll (ms)', '3000', NULL, 2),
    ((SELECT id FROM option_sets WHERE code = 'PAYMENT_METHODS'), 'SEPAY', 'Chuyển khoản ngân hàng (SePay)', 'Thanh toán QR, tự động xác nhận qua webhook', NULL, 1),
    ((SELECT id FROM option_sets WHERE code = 'PAYMENT_METHODS'), 'MOCK', 'Mock Payment', 'Phương thức giả lập cho dev/test', NULL, 2);
