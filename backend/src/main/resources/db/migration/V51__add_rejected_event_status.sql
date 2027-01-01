-- Seed full EVENT_STATUS option set and store rejection reason on events
INSERT INTO option_sets (code, name, description, status)
VALUES ('EVENT_STATUS', 'Trạng thái sự kiện', 'Các trạng thái sự kiện dùng trong admin', 'ACTIVE')
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    status = 'ACTIVE';

INSERT INTO option_set_values (option_set_id, code, name, value, color, sort_order, status)
VALUES
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PENDING_REVIEW', 'Chờ xét duyệt', 'PENDING_REVIEW', '#FF9800', 1, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PENDING', 'Bản nháp', 'PENDING', '#9E9E9E', 2, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'PUBLISHED', 'Đã xuất bản', 'PUBLISHED', '#4CAF50', 3, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'ONGOING', 'Đang diễn ra', 'ONGOING', '#2196F3', 4, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'CLOSED', 'Đã đóng', 'CLOSED', '#607D8B', 5, 'ACTIVE'),
    ((SELECT id FROM option_sets WHERE code = 'EVENT_STATUS'), 'REJECTED', 'Từ chối', 'REJECTED', '#F44336', 6, 'ACTIVE')
ON CONFLICT (option_set_id, code) DO UPDATE SET
    name = EXCLUDED.name,
    value = EXCLUDED.value,
    color = EXCLUDED.color,
    sort_order = EXCLUDED.sort_order,
    status = 'ACTIVE';

ALTER TABLE events ADD COLUMN IF NOT EXISTS rejection_reason VARCHAR(1000);
