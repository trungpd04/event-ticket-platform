-- SePay pull-based reconciliation settings (stored in WEBHOOK_CONFIG option set)
INSERT INTO option_set_values (option_set_id, code, name, name_en, value, sort_order, status)
VALUES
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'RECONCILIATION_ENABLED', 'Bật đối soát giao dịch tự động từ SePay', 'Enable automatic SePay reconciliation', 'false', 4, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'RECONCILIATION_API_TOKEN', 'API Token v2 của SePay (Bearer)', 'SePay v2 API Token (Bearer)', NULL, 5, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'RECONCILIATION_INTERVAL_MS', 'Chu kỳ chạy đối soát (ms)', 'Reconciliation interval (ms)', '300000', 6, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'RECONCILIATION_LOOKBACK_HOURS', 'Số giờ lùi lại khi đối soát', 'Reconciliation lookback hours', '24', 7, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'WEBHOOK_CONFIG'), 'RECONCILIATION_API_URL', 'URL API danh sách giao dịch SePay', 'SePay transactions API URL', 'https://userapi.sepay.vn/v2/transactions', 8, 'ACTIVE')
ON CONFLICT (option_set_id, code) DO NOTHING;
