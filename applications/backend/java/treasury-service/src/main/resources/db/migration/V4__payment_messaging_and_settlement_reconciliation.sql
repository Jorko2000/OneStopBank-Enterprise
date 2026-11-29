CREATE TABLE treasury_payment_instruction (
 id UUID PRIMARY KEY, instruction_reference VARCHAR(80) NOT NULL UNIQUE,
 debtor_account VARCHAR(100) NOT NULL, creditor_account VARCHAR(100) NOT NULL,
 debtor_agent_bic VARCHAR(11) NOT NULL, creditor_agent_bic VARCHAR(11) NOT NULL,
 currency CHAR(3) NOT NULL, amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
 remittance_information VARCHAR(140), requested_execution_at TIMESTAMPTZ NOT NULL,
 created_at TIMESTAMPTZ NOT NULL, CONSTRAINT ck_payment_distinct_accounts CHECK (debtor_account <> creditor_account)
);
CREATE INDEX ix_payment_instruction_execution ON treasury_payment_instruction(requested_execution_at, currency);
CREATE TABLE treasury_payment_message (
 id UUID PRIMARY KEY, instruction_id UUID NOT NULL REFERENCES treasury_payment_instruction(id),
 message_type VARCHAR(40) NOT NULL, message_reference VARCHAR(100) NOT NULL UNIQUE,
 payload_format VARCHAR(30) NOT NULL CHECK (payload_format IN ('ISO20022_PACS008','ISO20022_PACS002')),
 payload_hash CHAR(64) NOT NULL, status VARCHAR(20) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_payment_message_status_created ON treasury_payment_message(status, created_at);
CREATE TABLE treasury_payment_state_event (
 id UUID PRIMARY KEY, message_id UUID NOT NULL REFERENCES treasury_payment_message(id),
 previous_status VARCHAR(20), next_status VARCHAR(20) NOT NULL,
 reason VARCHAR(250), actor VARCHAR(100) NOT NULL, occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_payment_state_event_message_time ON treasury_payment_state_event(message_id, occurred_at);
CREATE TABLE treasury_payment_acknowledgement (
 id UUID PRIMARY KEY, message_id UUID NOT NULL REFERENCES treasury_payment_message(id),
 network_reference VARCHAR(120) NOT NULL, outcome VARCHAR(12) NOT NULL CHECK (outcome IN ('ACCEPTED','REJECTED','PENDING')),
 reason_code VARCHAR(50), received_at TIMESTAMPTZ NOT NULL,
 UNIQUE(message_id, network_reference),
 CONSTRAINT ck_ack_rejection_reason CHECK (outcome <> 'REJECTED' OR reason_code IS NOT NULL)
);
CREATE TABLE treasury_settlement_reconciliation (
 id UUID PRIMARY KEY, instruction_id UUID NOT NULL REFERENCES treasury_payment_instruction(id),
 statement_reference VARCHAR(120) NOT NULL, expected_amount_minor BIGINT NOT NULL CHECK (expected_amount_minor > 0),
 settled_amount_minor BIGINT NOT NULL CHECK (settled_amount_minor >= 0), currency CHAR(3) NOT NULL,
 status VARCHAR(30) NOT NULL, reconciled_at TIMESTAMPTZ NOT NULL,
 UNIQUE(statement_reference, instruction_id)
);
CREATE INDEX ix_settlement_recon_status_time ON treasury_settlement_reconciliation(status, reconciled_at);
