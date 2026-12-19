-- Customer-facing service and processing fees were removed by the all-in
-- ticket pricing model. Only organizer commission remains.
ALTER TABLE orders
    DROP CONSTRAINT IF EXISTS chk_orders_platform_service_fee,
    DROP CONSTRAINT IF EXISTS chk_orders_platform_processing_fee,
    DROP COLUMN IF EXISTS platform_service_fee,
    DROP COLUMN IF EXISTS platform_processing_fee;
