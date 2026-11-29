-- Expand card lifecycle without storing PAN, CVV, PIN or magnetic-stripe data.
ALTER TABLE bank_cards DROP CONSTRAINT IF EXISTS bank_cards_status_check;
ALTER TABLE bank_cards ADD CONSTRAINT bank_cards_status_check
  CHECK (status IN ('ACTIVE','FROZEN','BLOCKED','EXPIRED','CLOSED'));

CREATE TABLE merchant_terminals (
  id UUID PRIMARY KEY,
  merchant_id VARCHAR(120) NOT NULL,
  terminal_reference VARCHAR(120) NOT NULL UNIQUE,
  status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','SUSPENDED','RETIRED')),
  country_code CHAR(2) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_terminal_merchant ON merchant_terminals(merchant_id, status);

-- Store processor/network token references only. The underlying token vault is external.
CREATE TABLE card_network_token_refs (
  id UUID PRIMARY KEY,
  card_id UUID NOT NULL REFERENCES bank_cards(id),
  provider VARCHAR(60) NOT NULL,
  provider_token_reference VARCHAR(200) NOT NULL UNIQUE,
  token_status VARCHAR(20) NOT NULL CHECK (token_status IN ('ACTIVE','SUSPENDED','DELETED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_card_token_card ON card_network_token_refs(card_id);

CREATE TABLE card_authorization_audit (
  id UUID PRIMARY KEY,
  payment_id UUID REFERENCES card_payments(id),
  card_id UUID NOT NULL REFERENCES bank_cards(id),
  merchant_id VARCHAR(120) NOT NULL,
  terminal_id UUID REFERENCES merchant_terminals(id),
  decision VARCHAR(12) NOT NULL CHECK (decision IN ('APPROVED','DECLINED')),
  reason_code VARCHAR(60),
  amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
  currency CHAR(3) NOT NULL,
  entry_mode VARCHAR(20) NOT NULL CHECK (entry_mode IN ('CHIP','CONTACTLESS','ECOMMERCE','MANUAL','TOKEN')),
  occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_card_auth_card_time ON card_authorization_audit(card_id, occurred_at DESC);
CREATE INDEX idx_card_auth_merchant_time ON card_authorization_audit(merchant_id, occurred_at DESC);
