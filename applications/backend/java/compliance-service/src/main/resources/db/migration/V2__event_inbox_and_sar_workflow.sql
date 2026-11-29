CREATE TABLE compliance_event_inbox (
    event_id VARCHAR(120) PRIMARY KEY,
    event_type VARCHAR(120) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE suspicious_activity_reports (
    id UUID PRIMARY KEY,
    alert_id UUID NOT NULL UNIQUE REFERENCES aml_alerts(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT','IN_REVIEW','APPROVED','SUBMITTED','REJECTED')),
    narrative TEXT NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    submitted_at TIMESTAMPTZ
);
CREATE INDEX idx_sar_status_updated ON suspicious_activity_reports(status, updated_at);
