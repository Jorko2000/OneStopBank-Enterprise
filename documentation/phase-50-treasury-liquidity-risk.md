# Phase 50 — Treasury liquidity, correspondent banking and financial risk

## Scope
Adds domain foundations to the existing Java 21 Spring Boot `treasury-service` for point-in-time liquidity positions, nostro/vostro correspondent account classification, counterparty credit limits, dated cash-flow forecasts and net open FX exposure.

## Domain rules
- Monetary amounts are integer minor units and are always currency-scoped.
- Available liquidity is ledger balance minus encumbered funds; encumbrance cannot exceed the ledger balance.
- Counterparty exposure is evaluated against a limit in the same currency. The domain helper reports remaining capacity and utilization in basis points.
- Nostro/vostro perspective is explicit: `NOSTRO_OUR_ASSET` versus `VOSTRO_OUR_LIABILITY`.
- Cash-flow aggregation groups by value date AND currency. It never adds EUR to USD.
- FX exposure is assets minus liabilities by currency. Valuation rates are directional: base-currency major units per one source-currency major unit.

## Database migration
`V2__liquidity_risk_and_correspondent_accounts.sql` adds liquidity positions, correspondent accounts, counterparty limits, cash-flow forecasts, FX exposure snapshots and liquidity alerts. It includes check constraints and indexes. The migration is additive and retains V1 treasury tables.

## Verification
Pure Java domain sources can be compiled with Java 21 without Spring dependencies. JUnit tests are included in `LiquidityRiskDomainTest`; full Maven execution requires dependency resolution and a working Maven environment. No live bank/correspondent feeds, intraday settlement rails, treasury pricing engine or regulatory liquidity ratios are connected in this phase.

## Operational and regulatory boundary
This is a portfolio/reference implementation, not a regulatory liquidity reporting system. LCR/NSFR calculations, jurisdiction-specific reporting, approved stress assumptions, counterparty netting agreements and production treasury controls require institution-specific policy and validation. Never use these demo calculations to make live funding or regulatory decisions.
