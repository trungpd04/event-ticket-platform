-- Remove unused statuses from EVENT_STATUS dropdown options
-- Event only uses PENDING_REVIEW, PUBLISHED, CLOSED, REJECTED; PENDING and ONGOING are not assigned to events.
DELETE FROM option_set_values
WHERE option_set_id = (SELECT id FROM option_sets WHERE code = 'EVENT_STATUS')
  AND code IN ('PENDING', 'ONGOING');

UPDATE option_set_values
SET name = CASE code
    WHEN 'PENDING_REVIEW' THEN 'Chờ xét duyệt'
    WHEN 'PUBLISHED' THEN 'Đã xuất bản'
    WHEN 'CLOSED' THEN 'Đã đóng'
    WHEN 'REJECTED' THEN 'Từ chối'
    ELSE name
END
WHERE code IN ('PENDING_REVIEW', 'PUBLISHED', 'CLOSED', 'REJECTED')
  AND option_set_id = (SELECT id FROM option_sets WHERE code = 'EVENT_STATUS');
