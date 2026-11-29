CREATE TABLE currency_metadata (
  code CHAR(3) PRIMARY KEY,
  minor_unit_exponent SMALLINT NOT NULL CHECK (minor_unit_exponent BETWEEN 0 AND 4),
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
INSERT INTO currency_metadata(code,minor_unit_exponent) VALUES
 ('EUR',2),('USD',2),('GBP',2),('BGN',2),('CHF',2),('JPY',0),('KRW',0),('KWD',3),('BHD',3),('CLF',4)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE fx_quotes (
  id UUID PRIMARY KEY,
  base_currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
  quote_currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
  rate NUMERIC(24,12) NOT NULL CHECK (rate > 0),
  provider VARCHAR(80) NOT NULL,
  quote_status VARCHAR(16) NOT NULL CHECK (quote_status IN ('FIRM','INDICATIVE','EXPIRED','CONSUMED')),
  created_at TIMESTAMPTZ NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  consumed_by_reference VARCHAR(120),
  CHECK (base_currency <> quote_currency),
  CHECK (expires_at > created_at)
);
CREATE INDEX idx_fx_quotes_pair_expiry ON fx_quotes(base_currency,quote_currency,expires_at DESC);

CREATE TABLE savings_products (
  id UUID PRIMARY KEY,
  product_code VARCHAR(40) NOT NULL UNIQUE,
  currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
  annual_rate NUMERIC(9,8) NOT NULL CHECK (annual_rate BETWEEN 0 AND 1),
  day_count_convention VARCHAR(12) NOT NULL CHECK (day_count_convention IN ('ACT_365')),
  compounding_frequency VARCHAR(16) NOT NULL CHECK (compounding_frequency IN ('DAILY','MONTHLY','QUARTERLY','ANNUAL','NONE')),
  minimum_balance_minor BIGINT NOT NULL CHECK (minimum_balance_minor >= 0),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE interest_accruals (
  id UUID PRIMARY KEY,
  account_id UUID NOT NULL,
  savings_product_id UUID NOT NULL REFERENCES savings_products(id),
  currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
  principal_minor BIGINT NOT NULL CHECK (principal_minor >= 0),
  annual_rate NUMERIC(9,8) NOT NULL CHECK (annual_rate BETWEEN 0 AND 1),
  period_start DATE NOT NULL,
  period_end DATE NOT NULL,
  accrued_interest_minor BIGINT NOT NULL CHECK (accrued_interest_minor >= 0),
  posting_reference VARCHAR(120) UNIQUE,
  status VARCHAR(16) NOT NULL CHECK (status IN ('CALCULATED','POSTED','REVERSED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (period_end > period_start)
);
CREATE INDEX idx_interest_account_period ON interest_accruals(account_id,period_start,period_end);

CREATE TABLE merchant_settlement_lines (
  id UUID PRIMARY KEY,
  batch_id UUID NOT NULL,
  merchant_id VARCHAR(120) NOT NULL,
  currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
  captured_minor BIGINT NOT NULL CHECK (captured_minor >= 0),
  refunded_minor BIGINT NOT NULL CHECK (refunded_minor BETWEEN 0 AND captured_minor),
  fee_basis_points INTEGER NOT NULL CHECK (fee_basis_points BETWEEN 0 AND 10000),
  fixed_fee_minor BIGINT NOT NULL CHECK (fixed_fee_minor >= 0),
  fee_minor BIGINT NOT NULL CHECK (fee_minor >= 0),
  net_payable_minor BIGINT NOT NULL CHECK (net_payable_minor >= 0),
  payout_reference VARCHAR(120) UNIQUE,
  status VARCHAR(16) NOT NULL CHECK (status IN ('PREPARED','APPROVED','PAID','FAILED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (net_payable_minor = captured_minor - refunded_minor - fee_minor)
);
CREATE INDEX idx_settlement_lines_merchant ON merchant_settlement_lines(merchant_id,created_at DESC);
