-- Add English name for option set values and localize via Accept-Language
ALTER TABLE option_set_values ADD COLUMN IF NOT EXISTS name_en VARCHAR(255);

UPDATE option_set_values
SET name_en = CASE code
    WHEN 'PENDING_REVIEW' THEN 'Pending review'
    WHEN 'PENDING' THEN 'Draft'
    WHEN 'PUBLISHED' THEN 'Published'
    WHEN 'ONGOING' THEN 'Ongoing'
    WHEN 'CLOSED' THEN 'Closed'
    WHEN 'REJECTED' THEN 'Rejected'
    ELSE name_en
END
WHERE code IN ('PENDING_REVIEW', 'PENDING', 'PUBLISHED', 'ONGOING', 'CLOSED', 'REJECTED')
  AND option_set_id = (SELECT id FROM option_sets WHERE code = 'EVENT_STATUS');
