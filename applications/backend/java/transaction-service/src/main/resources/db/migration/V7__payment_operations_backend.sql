CREATE TABLE payment_operations_record (
 payment_id UUID PRIMARY KEY, payment_reference VARCHAR(120) NOT NULL UNIQUE,
 amount_minor BIGINT NOT NULL CHECK(amount_minor > 0), currency CHAR(3) NOT NULL,
 status VARCHAR(32) NOT NULL CHECK(status IN ('CREATED','RESERVED','DISPATCHED','SETTLED','FAILED','RETRY_QUEUED','RECONCILIATION_REQUIRED','CANCELLED','REJECTED')),
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL, version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_ops_payment_created ON payment_operations_record(created_at DESC);
CREATE INDEX idx_ops_payment_status ON payment_operations_record(status);
CREATE TABLE payment_operations_audit (
 audit_id UUID PRIMARY KEY, payment_id UUID NOT NULL REFERENCES payment_operations_record(payment_id),
 actor_id VARCHAR(180) NOT NULL, action VARCHAR(60) NOT NULL, reason VARCHAR(500) NOT NULL, occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_ops_audit_payment_time ON payment_operations_audit(payment_id,occurred_at DESC);
CREATE TABLE payment_operations_outbox (
 event_id UUID PRIMARY KEY, aggregate_id UUID NOT NULL REFERENCES payment_operations_record(payment_id),
 event_type VARCHAR(100) NOT NULL, payload TEXT NOT NULL, occurred_at TIMESTAMPTZ NOT NULL, published_at TIMESTAMPTZ
);
CREATE INDEX idx_ops_outbox_pending ON payment_operations_outbox(occurred_at) WHERE published_at IS NULL;
