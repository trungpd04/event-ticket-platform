UPDATE option_set_values
SET status = 'INACTIVE',
    updated_at = CURRENT_TIMESTAMP
WHERE option_set_id = (SELECT id FROM option_sets WHERE code = 'PAYMENT_METHODS')
  AND code = 'MOCK';
