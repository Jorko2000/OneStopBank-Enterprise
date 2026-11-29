CREATE TABLE transfers (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    source_account_id UUID NOT NULL,
    destination_account_id UUID NOT NULL,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    currency CHAR(3) NOT NULL,
    reference VARCHAR(120) NOT NULL,
    status VARCHAR(24) NOT NULL,
    risk_decision VARCHAR(30),
    risk_score INTEGER,
    ledger_transaction_id UUID,
    failure_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CHECK (source_account_id <> destination_account_id)
);
CREATE INDEX idx_transfers_status_created ON transfers(status, created_at);
