CREATE TABLE merchant_settlement_batches (
    id UUID PRIMARY KEY,
    merchant_id VARCHAR(120) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    gross_captured_minor BIGINT NOT NULL CHECK (gross_captured_minor >= 0),
    gross_refunded_minor BIGINT NOT NULL CHECK (gross_refunded_minor >= 0),
    net_settlement_minor BIGINT NOT NULL CHECK (net_settlement_minor >= 0),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PREPARED')),
    created_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (period_end >= period_start),
    CHECK (gross_refunded_minor <= gross_captured_minor),
    CHECK (net_settlement_minor = gross_captured_minor - gross_refunded_minor),
    CONSTRAINT uk_settlement_merchant_period UNIQUE (merchant_id,period_start,period_end)
);
CREATE INDEX idx_settlement_merchant_created ON merchant_settlement_batches(merchant_id,created_at DESC);
