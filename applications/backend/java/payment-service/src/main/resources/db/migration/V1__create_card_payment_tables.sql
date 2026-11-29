CREATE TABLE bank_cards (
    id UUID PRIMARY KEY,
    customer_id VARCHAR(100) NOT NULL,
    account_id UUID NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','FROZEN')),
    per_transaction_limit_minor BIGINT NOT NULL CHECK (per_transaction_limit_minor > 0),
    daily_limit_minor BIGINT NOT NULL CHECK (daily_limit_minor > 0),
    spent_today_minor BIGINT NOT NULL DEFAULT 0 CHECK (spent_today_minor >= 0),
    spend_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (per_transaction_limit_minor <= daily_limit_minor)
);
CREATE INDEX idx_cards_owner ON bank_cards(customer_id);

CREATE TABLE card_payments (
    id UUID PRIMARY KEY,
    card_id UUID NOT NULL REFERENCES bank_cards(id),
    account_id UUID NOT NULL,
    customer_id VARCHAR(100) NOT NULL,
    merchant_id VARCHAR(120) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    captured_minor BIGINT NOT NULL DEFAULT 0 CHECK (captured_minor >= 0),
    refunded_minor BIGINT NOT NULL DEFAULT 0 CHECK (refunded_minor >= 0),
    currency CHAR(3) NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('AUTHORIZED','CAPTURED','PARTIALLY_REFUNDED','REFUNDED','REVERSED')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (refunded_minor <= captured_minor),
    CHECK (captured_minor <= amount_minor)
);
CREATE INDEX idx_payment_card ON card_payments(card_id);
CREATE INDEX idx_payment_customer ON card_payments(customer_id);
