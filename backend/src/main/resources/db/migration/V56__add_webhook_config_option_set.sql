-- Webhook inbox worker configuration option set (values can be tuned at runtime via admin API)
INSERT INTO option_sets (code, name, description, status)
VALUES ('WEBHOOK_CONFIG', 'Cấu hình xử lý Webhook', 'Cấu hình hàng đợi và retry webhook thanh toán', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;

INSERT INTO option_set_values (option_set_id, code, name, name_en, value, sort_order, status)
VALUES
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'INBOX_POLL_INTERVAL_MS', 'Chu kỳ quét hàng đợi webhook (ms)', 'Webhook queue poll interval (ms)', '5000', 1, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'INBOX_MAX_RETRIES', 'Số lần retry tối đa mỗi webhook', 'Max webhook retry attempts', '20', 2, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'INBOX_BATCH_SIZE', 'Số bản ghi xử lý mỗi lượt', 'Batch size per poll', '20', 3, 'ACTIVE')
ON CONFLICT (option_set_id, code) DO NOTHING;
