CREATE TABLE risk_decision_audit (
    id UUID PRIMARY KEY,
    transfer_id UUID NOT NULL REFERENCES transfers(id),
    decision VARCHAR(30) NOT NULL,
    risk_score INTEGER NOT NULL CHECK (risk_score BETWEEN 0 AND 100),
    reason_codes TEXT NOT NULL,
    model_version VARCHAR(80) NOT NULL,
    policy_version VARCHAR(80),
    evaluated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_risk_audit_transfer_time
    ON risk_decision_audit (transfer_id, evaluated_at);
