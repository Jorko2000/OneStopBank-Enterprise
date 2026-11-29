-- Phase 50: liquidity, correspondent accounts, counterparty limits and FX exposure.
CREATE TABLE treasury_liquidity_positions (
 id UUID PRIMARY KEY, entity_id VARCHAR(120) NOT NULL, currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
 ledger_balance_minor BIGINT NOT NULL CHECK (ledger_balance_minor >= 0), encumbered_minor BIGINT NOT NULL CHECK (encumbered_minor BETWEEN 0 AND ledger_balance_minor),
 available_minor BIGINT GENERATED ALWAYS AS (ledger_balance_minor - encumbered_minor) STORED,
 as_of TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(entity_id,currency,as_of)
);
CREATE INDEX idx_liquidity_position_asof ON treasury_liquidity_positions(entity_id,as_of DESC);
CREATE TABLE treasury_correspondent_accounts (
 id UUID PRIMARY KEY, correspondent_id VARCHAR(120) NOT NULL, account_reference VARCHAR(160) NOT NULL,
 currency CHAR(3) NOT NULL REFERENCES currency_metadata(code), perspective VARCHAR(24) NOT NULL CHECK (perspective IN ('NOSTRO_OUR_ASSET','VOSTRO_OUR_LIABILITY')),
 active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(correspondent_id,account_reference)
);
CREATE TABLE treasury_counterparty_limits (
 id UUID PRIMARY KEY, counterparty_id VARCHAR(120) NOT NULL, currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
 limit_minor BIGINT NOT NULL CHECK(limit_minor > 0), current_exposure_minor BIGINT NOT NULL DEFAULT 0 CHECK(current_exposure_minor >= 0),
 effective_from TIMESTAMPTZ NOT NULL, expires_at TIMESTAMPTZ, version BIGINT NOT NULL DEFAULT 0,
 CHECK(expires_at IS NULL OR expires_at > effective_from), UNIQUE(counterparty_id,currency,effective_from)
);
CREATE TABLE treasury_cashflow_forecasts (
 id UUID PRIMARY KEY, forecast_date DATE NOT NULL, currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
 inflow_minor BIGINT NOT NULL CHECK(inflow_minor >= 0), outflow_minor BIGINT NOT NULL CHECK(outflow_minor >= 0),
 net_flow_minor BIGINT GENERATED ALWAYS AS (inflow_minor - outflow_minor) STORED,
 scenario VARCHAR(24) NOT NULL CHECK(scenario IN ('BASE','STRESS','OPTIMISTIC')), source_reference VARCHAR(160), created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 UNIQUE(forecast_date,currency,scenario,source_reference)
);
CREATE TABLE treasury_fx_exposures (
 id UUID PRIMARY KEY, as_of TIMESTAMPTZ NOT NULL, currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
 asset_minor BIGINT NOT NULL CHECK(asset_minor >= 0), liability_minor BIGINT NOT NULL CHECK(liability_minor >= 0),
 net_open_minor BIGINT GENERATED ALWAYS AS (asset_minor - liability_minor) STORED,
 valuation_rate NUMERIC(24,12) CHECK(valuation_rate IS NULL OR valuation_rate > 0), valuation_currency CHAR(3) REFERENCES currency_metadata(code),
 UNIQUE(as_of,currency)
);
CREATE TABLE treasury_liquidity_alerts (
 id UUID PRIMARY KEY, entity_id VARCHAR(120) NOT NULL, currency CHAR(3) NOT NULL REFERENCES currency_metadata(code),
 threshold_minor BIGINT NOT NULL CHECK(threshold_minor >= 0), observed_available_minor BIGINT NOT NULL,
 severity VARCHAR(12) NOT NULL CHECK(severity IN ('LOW','MEDIUM','HIGH','CRITICAL')), status VARCHAR(16) NOT NULL CHECK(status IN ('OPEN','ACKNOWLEDGED','RESOLVED')),
 observed_at TIMESTAMPTZ NOT NULL, resolved_at TIMESTAMPTZ, CHECK(resolved_at IS NULL OR resolved_at >= observed_at)
);
CREATE INDEX idx_liquidity_alerts_open ON treasury_liquidity_alerts(status,severity,observed_at DESC);
