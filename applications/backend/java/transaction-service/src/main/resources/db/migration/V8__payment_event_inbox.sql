CREATE TABLE payment_event_inbox (
  event_id UUID PRIMARY KEY,
  event_type VARCHAR(100) NOT NULL,
  aggregate_id VARCHAR(200) NOT NULL,
  source_topic VARCHAR(200) NOT NULL,
  occurred_at TIMESTAMPTZ NOT NULL,
  payload JSONB NOT NULL,
  received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  processed_at TIMESTAMPTZ
);
CREATE INDEX idx_payment_event_inbox_unprocessed ON payment_event_inbox(received_at) WHERE processed_at IS NULL;
