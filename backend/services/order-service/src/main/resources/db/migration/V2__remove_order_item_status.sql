-- Item preparation is tracked at the order level in the V1 serving workflow.
DROP INDEX IF EXISTS idx_order_items_status;
ALTER TABLE order_items DROP CONSTRAINT IF EXISTS chk_order_items_status;
ALTER TABLE order_items DROP COLUMN IF EXISTS status;
