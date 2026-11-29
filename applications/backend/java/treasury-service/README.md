# Treasury Service — Phase 46

Java 21 / Spring Boot 3.4 service foundation for treasury and savings domain calculations.

## Delivered domain capabilities

- ISO currency minor-unit exponent metadata (including 0-, 2- and 3-decimal currencies).
- Firm FX quote model with explicit rate direction, validity window and deterministic conversion rounding.
- ACT/365 simple-interest accrual calculator. Calculation and ledger posting are intentionally separate operations.
- Merchant settlement calculator that separates captured principal, refunds, percentage fees, fixed fees and net payout.
- PostgreSQL/Flyway schema for currency metadata, FX quotes, savings products, interest accruals and settlement lines.

## Run tests

```bash
mvn test
```

## Run locally

Start PostgreSQL from the repository root, then:

```bash
mvn spring-boot:run
```

Default port: `8089`.

## Financial controls and boundaries

- All persisted monetary amounts are integer minor units; FX rates and annual rates use `BigDecimal`/PostgreSQL `NUMERIC`.
- FX rates are quote-currency major units per one base-currency major unit. A quote expires at `expiresAt` (exclusive).
- Currency exponent support is a curated demo allowlist, not a complete dynamically maintained ISO-4217 registry. Production metadata must be governed and versioned.
- Interest uses ACT/365 simple accrual. Compounding and posting schedules are separate product rules and are not silently inferred.
- Settlement calculations do not initiate bank payouts. Approval, ledger posting, payout-provider integration, reconciliation and idempotent state transitions remain required before real funds movement.
- No external FX market feed is connected; rate provider is metadata only.
- API authorization and account ownership checks must be enforced before exposing customer operations. Do not accept client-supplied authoritative rates or interest rates.
