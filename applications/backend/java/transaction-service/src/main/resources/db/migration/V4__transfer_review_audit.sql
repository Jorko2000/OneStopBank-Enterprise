CREATE TABLE transfer_review_audit (
    id UUID PRIMARY KEY,
    transfer_id UUID NOT NULL REFERENCES transfers(id),
    actor_subject VARCHAR(120) NOT NULL,
    decision VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_transfer_review_audit_transfer ON transfer_review_audit(transfer_id, created_at DESC);
