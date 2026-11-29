-- Merchant acquiring foundations. KYB evidence is stored by reference in a controlled evidence vault.
CREATE TABLE merchant_profiles (
  id UUID PRIMARY KEY,
  legal_name VARCHAR(240) NOT NULL,
  registration_country CHAR(2) NOT NULL,
  registration_number VARCHAR(120) NOT NULL,
  kyb_evidence_reference VARCHAR(240) NOT NULL,
  status VARCHAR(24) NOT NULL CHECK (status IN ('PENDING_KYB','UNDER_REVIEW','ACTIVE','SUSPENDED','REJECTED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (registration_country, registration_number)
);
CREATE INDEX idx_merchant_profiles_status ON merchant_profiles(status, updated_at DESC);

CREATE TABLE merchant_pricing_profiles (
  id UUID PRIMARY KEY,
  merchant_id VARCHAR(120) NOT NULL,
  currency CHAR(3) NOT NULL,
  fee_basis_points INTEGER NOT NULL CHECK (fee_basis_points BETWEEN 0 AND 10000),
  fixed_fee_minor BIGINT NOT NULL CHECK (fixed_fee_minor >= 0),
  minimum_fee_minor BIGINT NOT NULL CHECK (minimum_fee_minor >= 0),
  maximum_fee_minor BIGINT NOT NULL CHECK (maximum_fee_minor >= minimum_fee_minor),
  effective_from TIMESTAMPTZ NOT NULL,
  effective_to TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (effective_to IS NULL OR effective_to > effective_from)
);
CREATE INDEX idx_merchant_pricing_effective ON merchant_pricing_profiles(merchant_id, currency, effective_from DESC);

CREATE TABLE acquirer_route_configs (
  id UUID PRIMARY KEY,
  merchant_id VARCHAR(120) NOT NULL,
  provider_code VARCHAR(60) NOT NULL,
  priority INTEGER NOT NULL CHECK (priority > 0),
  enabled BOOLEAN NOT NULL DEFAULT true,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (merchant_id, provider_code),
  UNIQUE (merchant_id, priority)
);

CREATE TABLE chargeback_cases (
  id UUID PRIMARY KEY,
  payment_id UUID NOT NULL REFERENCES card_payments(id),
  disputed_amount_minor BIGINT NOT NULL CHECK (disputed_amount_minor > 0),
  currency CHAR(3) NOT NULL,
  reason_code VARCHAR(40) NOT NULL,
  status VARCHAR(24) NOT NULL CHECK (status IN ('RECEIVED','UNDER_REVIEW','REPRESENTED','ACCEPTED','WON','LOST','CLOSED')),
  external_case_reference VARCHAR(160) UNIQUE,
  response_deadline TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_chargeback_status_deadline ON chargeback_cases(status, response_deadline);
CREATE INDEX idx_chargeback_payment ON chargeback_cases(payment_id);

CREATE TABLE clearing_file_batches (
  id UUID PRIMARY KEY,
  provider_code VARCHAR(60) NOT NULL,
  file_reference VARCHAR(180) NOT NULL,
  file_sha256 CHAR(64) NOT NULL,
  status VARCHAR(24) NOT NULL CHECK (status IN ('RECEIVED','VALIDATED','RECONCILING','RECONCILED','REJECTED')),
  record_count INTEGER NOT NULL DEFAULT 0 CHECK (record_count >= 0),
  accepted_amount_minor BIGINT NOT NULL DEFAULT 0 CHECK (accepted_amount_minor >= 0),
  received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (provider_code, file_reference),
  UNIQUE (provider_code, file_sha256)
);
CREATE TABLE clearing_reconciliation_items (
  id UUID PRIMARY KEY,
  batch_id UUID NOT NULL REFERENCES clearing_file_batches(id),
  external_reference VARCHAR(180) NOT NULL,
  internal_payment_id UUID REFERENCES card_payments(id),
  amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
  currency CHAR(3) NOT NULL,
  status VARCHAR(24) NOT NULL CHECK (status IN ('MATCHED','MISSING_INTERNAL','AMOUNT_MISMATCH','DUPLICATE_EXTERNAL','INVALID')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (batch_id, external_reference)
);
CREATE INDEX idx_clearing_items_status ON clearing_reconciliation_items(batch_id, status);
