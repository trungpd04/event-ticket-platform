-- Buyers pay the advertised ticket price only. Platform revenue is collected
-- from the organizer commission; legacy fee columns remain for paid-order audit.
UPDATE fee_policies
SET customer_fee_rate = 0,
    customer_flat_fee = 0,
    updated_at = CURRENT_TIMESTAMP
WHERE customer_fee_rate <> 0
   OR customer_flat_fee <> 0;

UPDATE events
SET customer_fee_rate_snapshot = 0,
    customer_flat_fee_snapshot = 0,
    updated_at = CURRENT_TIMESTAMP
WHERE COALESCE(customer_fee_rate_snapshot, 0) <> 0
   OR COALESCE(customer_flat_fee_snapshot, 0) <> 0;

UPDATE orders
SET platform_fee = 0,
    platform_service_fee = 0,
    platform_processing_fee = 0,
    final_amount = GREATEST(total_ticket_amount - discount_amount, 0),
    updated_at = CURRENT_TIMESTAMP
WHERE status = 'PENDING_PAYMENT';

ALTER TABLE fee_policies
    ADD CONSTRAINT chk_fee_policy_customer_rate_zero CHECK (customer_fee_rate = 0),
    ADD CONSTRAINT chk_fee_policy_customer_flat_fee_zero CHECK (customer_flat_fee = 0);
