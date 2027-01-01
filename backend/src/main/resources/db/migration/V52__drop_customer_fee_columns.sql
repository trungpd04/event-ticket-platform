-- Drop unused customer fee columns; only organizer commission remains
ALTER TABLE fee_policies
    DROP CONSTRAINT IF EXISTS chk_fee_policy_customer_rate,
    DROP CONSTRAINT IF EXISTS chk_fee_policy_flat_fee,
    DROP CONSTRAINT IF EXISTS chk_fee_policy_customer_rate_zero,
    DROP CONSTRAINT IF EXISTS chk_fee_policy_customer_flat_fee_zero;

ALTER TABLE fee_policies
    DROP COLUMN IF EXISTS customer_fee_rate,
    DROP COLUMN IF EXISTS customer_flat_fee;

ALTER TABLE events
    DROP COLUMN IF EXISTS customer_fee_rate_snapshot,
    DROP COLUMN IF EXISTS customer_flat_fee_snapshot;
