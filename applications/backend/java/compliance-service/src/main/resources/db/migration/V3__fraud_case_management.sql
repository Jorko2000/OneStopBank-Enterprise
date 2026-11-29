CREATE TABLE fraud_cases (
 id UUID PRIMARY KEY,
 alert_id UUID NOT NULL UNIQUE REFERENCES aml_alerts(id),
 status VARCHAR(20) NOT NULL CHECK (status IN ('NEW','IN_PROGRESS','ESCALATED','CLOSED')),
 priority VARCHAR(20) NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
 assigned_to VARCHAR(120),
 created_at TIMESTAMPTZ NOT NULL,
 updated_at TIMESTAMPTZ NOT NULL,
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_fraud_case_queue ON fraud_cases(status,priority,updated_at);
CREATE TABLE fraud_case_notes (
 id UUID PRIMARY KEY,
 case_id UUID NOT NULL REFERENCES fraud_cases(id),
 author_subject VARCHAR(120) NOT NULL,
 note_type VARCHAR(30) NOT NULL CHECK (note_type IN ('INVESTIGATION','EVIDENCE_REFERENCE','DECISION')),
 content TEXT NOT NULL CHECK (length(content) BETWEEN 1 AND 5000),
 created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_case_notes_case_time ON fraud_case_notes(case_id,created_at);
