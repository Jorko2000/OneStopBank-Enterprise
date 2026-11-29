CREATE TABLE kyc_profiles (
    customer_id VARCHAR(120) PRIMARY KEY,
    legal_name VARCHAR(200) NOT NULL,
    country_code CHAR(2) NOT NULL,
    date_of_birth DATE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','VERIFIED','REJECTED','EXPIRED')),
    risk_rating VARCHAR(20) NOT NULL CHECK (risk_rating IN ('LOW','MEDIUM','HIGH')),
    evidence_reference VARCHAR(200),
    reviewed_by VARCHAR(120),
    reviewed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE aml_alerts (
    id UUID PRIMARY KEY,
    source_event_id VARCHAR(120) NOT NULL UNIQUE,
    customer_id VARCHAR(120) NOT NULL,
    transaction_id VARCHAR(120) NOT NULL,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    currency CHAR(3) NOT NULL,
    rule_codes TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN','UNDER_REVIEW','ESCALATED','CLOSED_FALSE_POSITIVE','CLOSED_REPORTED')),
    rationale TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    reviewed_by VARCHAR(120),
    reviewed_at TIMESTAMPTZ
);
CREATE INDEX idx_aml_alerts_status_created ON aml_alerts(status, created_at);
CREATE INDEX idx_aml_alerts_customer_created ON aml_alerts(customer_id, created_at);
CREATE TABLE compliance_audit (
    id UUID PRIMARY KEY,
    target_type VARCHAR(40) NOT NULL,
    target_id VARCHAR(120) NOT NULL,
    action VARCHAR(40) NOT NULL,
    actor_subject VARCHAR(120) NOT NULL,
    rationale VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_compliance_audit_target ON compliance_audit(target_type, target_id, created_at);
