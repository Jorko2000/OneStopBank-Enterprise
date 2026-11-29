-- Local-only database bootstrap. Each service should receive its own database/user
-- in later hardening work; this single local database is for quick-start convenience.
CREATE SCHEMA IF NOT EXISTS account_service;
CREATE SCHEMA IF NOT EXISTS ledger_service;
CREATE SCHEMA IF NOT EXISTS transaction_service;
CREATE SCHEMA IF NOT EXISTS payment_service;
