ALTER TABLE payment_operations_outbox ADD COLUMN lease_owner VARCHAR(160);
ALTER TABLE payment_operations_outbox ADD COLUMN lease_until TIMESTAMPTZ;
CREATE INDEX idx_payment_ops_outbox_lease ON payment_operations_outbox(lease_until,occurred_at) WHERE published_at IS NULL;
