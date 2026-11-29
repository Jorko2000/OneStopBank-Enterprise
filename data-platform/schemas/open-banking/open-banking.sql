-- PostgreSQL reference schema for a durable Open Banking implementation.
-- Production deployment must use encrypted provider tokens and managed secrets.
CREATE TABLE IF NOT EXISTS ob_consent (
  consent_id UUID PRIMARY KEY,
  subject_id VARCHAR(200) NOT NULL,
  provider_id VARCHAR(80) NOT NULL,
  scopes TEXT[] NOT NULL,
  status VARCHAR(32) NOT NULL CHECK (status IN ('AWAITING_AUTHORIZATION','AUTHORIZED','REVOKED','EXPIRED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at TIMESTAMPTZ NOT NULL,
  authorized_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ,
  provider_consent_reference VARCHAR(160),
  version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ob_consent_subject_status ON ob_consent(subject_id, status, expires_at);

CREATE TABLE IF NOT EXISTS ob_payment_initiation (
  payment_id UUID PRIMARY KEY,
  subject_id VARCHAR(200) NOT NULL,
  provider_id VARCHAR(80) NOT NULL,
  debtor_account_id UUID NOT NULL,
  creditor_iban VARCHAR(34) NOT NULL,
  amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
  currency CHAR(3) NOT NULL,
  reference VARCHAR(140),
  status VARCHAR(40) NOT NULL CHECK (status IN ('RECEIVED','PENDING_AUTHORIZATION','ACCEPTED','REJECTED','SETTLED','FAILED')),
  idempotency_key VARCHAR(128) NOT NULL,
  provider_payment_reference VARCHAR(160),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE(subject_id, idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_ob_payment_subject_created ON ob_payment_initiation(subject_id, created_at DESC);

CREATE TABLE IF NOT EXISTS ob_provider_webhook_inbox (
  event_id VARCHAR(160) PRIMARY KEY,
  provider_id VARCHAR(80) NOT NULL,
  event_type VARCHAR(120) NOT NULL,
  payload JSONB NOT NULL,
  received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  processed_at TIMESTAMPTZ,
  processing_status VARCHAR(24) NOT NULL DEFAULT 'RECEIVED'
    CHECK (processing_status IN ('RECEIVED','PROCESSING','PROCESSED','FAILED'))
);
