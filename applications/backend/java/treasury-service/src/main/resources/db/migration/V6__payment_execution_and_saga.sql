CREATE TABLE payment_execution (
  execution_id UUID PRIMARY KEY,
  instruction_id UUID NOT NULL REFERENCES payment_instruction(instruction_id),
  idempotency_key VARCHAR(160) NOT NULL UNIQUE,
  request_fingerprint VARCHAR(160) NOT NULL,
  execution_state VARCHAR(32) NOT NULL CHECK (execution_state IN ('CREATED','RESERVED','DISPATCHED','SETTLED','FAILED','COMPENSATION_REQUIRED','COMPENSATED')),
  version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
  failure_code VARCHAR(100),
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL,
  CHECK (updated_at >= created_at),
  CHECK (execution_state <> 'FAILED' OR NULLIF(TRIM(failure_code),'') IS NOT NULL)
);
CREATE INDEX idx_payment_execution_instruction ON payment_execution(instruction_id, created_at DESC);
CREATE TABLE payment_saga_step (
  saga_step_id UUID PRIMARY KEY,
  execution_id UUID NOT NULL REFERENCES payment_execution(execution_id),
  step_sequence INTEGER NOT NULL CHECK (step_sequence > 0),
  step_name VARCHAR(100) NOT NULL,
  forward_command JSONB NOT NULL,
  compensation_command JSONB NOT NULL,
  step_status VARCHAR(32) NOT NULL CHECK (step_status IN ('PENDING','COMPLETED','COMPENSATION_PENDING','COMPENSATED','FAILED')),
  failure_code VARCHAR(100),
  updated_at TIMESTAMPTZ NOT NULL,
  UNIQUE(execution_id, step_sequence),
  UNIQUE(execution_id, step_name)
);
CREATE INDEX idx_payment_saga_compensation ON payment_saga_step(execution_id, step_sequence DESC) WHERE step_status IN ('COMPLETED','COMPENSATION_PENDING');
CREATE TABLE payment_execution_event (
  event_id UUID PRIMARY KEY,
  execution_id UUID NOT NULL REFERENCES payment_execution(execution_id),
  event_sequence BIGINT NOT NULL CHECK (event_sequence > 0),
  previous_state VARCHAR(32),
  new_state VARCHAR(32) NOT NULL,
  event_payload JSONB NOT NULL,
  occurred_at TIMESTAMPTZ NOT NULL,
  UNIQUE(execution_id, event_sequence)
);
