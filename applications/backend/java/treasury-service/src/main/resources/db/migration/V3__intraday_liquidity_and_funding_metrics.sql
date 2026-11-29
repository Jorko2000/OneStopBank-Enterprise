-- Immutable intraday movements; idempotency is scoped to account.
CREATE TABLE IF NOT EXISTS intraday_liquidity_movements (
    id UUID PRIMARY KEY,
    account_id VARCHAR(100) NOT NULL,
    currency CHAR(3) NOT NULL,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    direction VARCHAR(8) NOT NULL CHECK (direction IN ('CREDIT','DEBIT')),
    source_reference VARCHAR(160) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (account_id, idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_intraday_movement_account_time
    ON intraday_liquidity_movements(account_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS liquidity_thresholds (
    id UUID PRIMARY KEY,
    account_id VARCHAR(100) NOT NULL,
    currency CHAR(3) NOT NULL,
    minimum_available_minor BIGINT NOT NULL CHECK (minimum_available_minor >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (account_id, currency)
);
CREATE TABLE IF NOT EXISTS liquidity_stress_runs (
    id UUID PRIMARY KEY,
    scenario_name VARCHAR(120) NOT NULL,
    hqla_haircut_bps INTEGER NOT NULL CHECK (hqla_haircut_bps BETWEEN 0 AND 10000),
    additional_outflow_bps INTEGER NOT NULL CHECK (additional_outflow_bps BETWEEN 0 AND 100000),
    additional_outflow_minor BIGINT NOT NULL CHECK (additional_outflow_minor >= 0),
    baseline_hqla_minor BIGINT NOT NULL CHECK (baseline_hqla_minor >= 0),
    baseline_outflow_minor BIGINT NOT NULL CHECK (baseline_outflow_minor >= 0),
    stressed_hqla_minor BIGINT NOT NULL,
    stressed_outflow_minor BIGINT NOT NULL,
    net_liquidity_minor BIGINT NOT NULL,
    currency CHAR(3) NOT NULL,
    as_of TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS liquidity_regulatory_metrics (
    id UUID PRIMARY KEY,
    metric_type VARCHAR(8) NOT NULL CHECK (metric_type IN ('LCR','NSFR')),
    currency CHAR(3) NOT NULL,
    numerator_minor BIGINT NOT NULL CHECK (numerator_minor >= 0),
    denominator_minor BIGINT NOT NULL CHECK (denominator_minor >= 0),
    ratio_bps BIGINT NOT NULL CHECK (ratio_bps >= 0),
    policy_version VARCHAR(80) NOT NULL,
    as_of DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (metric_type, currency, policy_version, as_of)
);
