ALTER TABLE transfers ADD COLUMN customer_id VARCHAR(100);
UPDATE transfers SET customer_id = 'legacy-unassigned' WHERE customer_id IS NULL;
ALTER TABLE transfers ALTER COLUMN customer_id SET NOT NULL;
CREATE INDEX idx_transfers_customer_created ON transfers(customer_id, created_at DESC);
