CREATE TABLE operations_audit_events (
    id UUID PRIMARY KEY,
    actor_subject VARCHAR(120) NOT NULL,
    action VARCHAR(60) NOT NULL,
    target_type VARCHAR(40) NOT NULL,
    target_id VARCHAR(80) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_operations_audit_created ON operations_audit_events(created_at DESC);
CREATE INDEX idx_operations_audit_target ON operations_audit_events(target_type, target_id);
