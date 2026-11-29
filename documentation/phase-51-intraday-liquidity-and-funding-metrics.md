# Phase 51 — Intraday liquidity and funding metrics

## Scope

Phase 51 extends the treasury domain with immutable intraday cash movements,
account-level idempotency keys, minimum-liquidity thresholds, configurable
liquidity stress scenarios, and LCR-/NSFR-style ratio arithmetic.

## Domain capabilities

- `IntradayLiquidityMovement` validates positive minor-unit amounts, currency,
  direction, source reference and idempotency key. A movement exposes a signed
  amount; persistence enforces uniqueness of `(account_id, idempotency_key)`.
- `LiquidityThreshold` evaluates a currency-specific minimum available balance
  and reports a non-negative shortfall.
- `LiquidityStressScenario` applies an HQLA haircut and configurable additional
  outflow factor/amount. It returns stressed HQLA, stressed outflows and net
  liquidity.
- `LiquidityCoverage` computes an LCR-style ratio in basis points from eligible
  HQLA and 30-day net cash outflows.
- `NetStableFunding` computes an NSFR-style ratio in basis points from available
  and required stable funding.

## Persistence

Flyway migration `V3__intraday_liquidity_and_funding_metrics.sql` adds intraday
movements, liquidity thresholds, stress-run snapshots and policy-versioned
regulatory metric snapshots. The movement table has an account-scoped unique
idempotency constraint and a time-series lookup index.

## Important interpretation and production boundaries

These are calculation primitives, not a complete regulatory reporting engine.
Eligibility rules, cash-flow classifications, runoff/ASF/RSF factors, caps,
exceptions, consolidation scope and reporting calendars must come from an
approved, versioned policy configuration and be independently validated. The
ratio classes accept already-policy-weighted input amounts; they do not classify
assets or liabilities. Stress parameters are user-configurable and are not
presented as regulator-prescribed scenarios.

The movement model and schema do not yet provide a transactional posting service,
streaming balance projection, deduplication repository implementation, alert
delivery, or reconciliation against external correspondent statements. Database
uniqueness is a persistence safeguard, not a substitute for handling duplicate
key conflicts in an application transaction. No SWIFT connectivity, central-bank
settlement access, regulatory certification or production readiness is claimed.

## Validation

The treasury domain sources compile with Java 21-compatible `javac`. The added
JUnit tests cover signed movement direction, idempotency-key validation,
threshold breach, stress arithmetic, ratio calculations and zero denominators.
Run the full service tests and Flyway migration against PostgreSQL in the normal
Docker/Maven environment before integration or deployment.
