ALTER TABLE otps
    ADD COLUMN failed_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN locked_until TIMESTAMP;

CREATE INDEX idx_otps_email_type_created_at
    ON otps (LOWER(email), type, created_at DESC);

INSERT INTO option_sets (code, name, description, status)
VALUES ('OTP_CONFIG', 'Cấu hình OTP', 'Thời hạn và giới hạn gửi/xác minh OTP', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;

INSERT INTO option_set_values (option_set_id, code, name, value, sort_order, status)
VALUES
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'EXPIRY_MINUTES', 'Thời hạn OTP (phút)', '5', 1, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'COOLDOWN_SECONDS', 'Khoảng cách tối thiểu giữa hai lần gửi (giây)', '60', 2, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'MAX_REQUESTS', 'Số lần gửi tối đa trong cửa sổ', '5', 3, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'REQUEST_WINDOW_MINUTES', 'Cửa sổ giới hạn gửi (phút)', '15', 4, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'MAX_FAILED_ATTEMPTS', 'Số lần nhập sai tối đa', '5', 5, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'OTP_CONFIG'), 'LOCK_MINUTES', 'Thời gian khóa xác minh (phút)', '15', 6, 'ACTIVE')
ON CONFLICT (option_set_id, code) DO NOTHING;
