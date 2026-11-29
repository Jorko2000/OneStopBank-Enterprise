# Phase 49 — Merchant Acquiring, Disputes and Clearing

## Scope

Phase 49 adds merchant KYB lifecycle foundations, merchant pricing calculations, provider-neutral acquirer routing contracts, chargeback state transitions and clearing-file reconciliation primitives to the existing Java payment service.

## Components

- `MerchantProfile`: `PENDING_KYB → UNDER_REVIEW → ACTIVE` with rejection and suspension/reactivation paths. KYB documents are represented by an opaque evidence reference; the application does not store document bytes or identity data in this aggregate.
- `MerchantPricing`: integer minor-unit fee calculation using basis points, a fixed fee and configured floor/ceiling. It is a calculation primitive, not a complete interchange qualification engine.
- `AcquirerAdapter` / `AcquirerRouter`: provider-neutral authorization/reversal boundary and allowlisted provider selection. Commands contain token references only, never PAN/CVV/PIN.
- `ChargebackCase`: controlled dispute lifecycle with representment and outcome transitions.
- `ClearingReconciliation`: validates rows, counts duplicate external references and totals accepted amounts. It does not autonomously post ledger entries.

## Database migration

Flyway migration `V4__merchant_acquiring_chargebacks_and_clearing.sql` adds merchant profiles, pricing profiles, acquirer route configuration, chargeback cases, clearing batches and reconciliation items.

## Security and financial controls

- KYB evidence remains in a separately controlled evidence store; only a reference is persisted here.
- Merchant activation must be restricted to authorized onboarding/compliance roles when API wiring is added.
- Acquirer provider codes are allowlisted; no dynamic class loading or user-supplied endpoint selection is permitted.
- Idempotency, provider signature validation, dual control for manual adjustments, ledger posting and immutable audit events must be enforced by the orchestration layer before live processing.
- No raw cardholder data is accepted by the adapter contract.
- Clearing validation is separated from financial posting; unmatched/mismatched rows require an exception workflow.

## API / integration status

This phase adds domain primitives and persistence schema only. It does not add merchant onboarding HTTP endpoints, connect a real acquirer, parse a network-specific clearing format, or post chargeback/clearing movements to the ledger. A simulator/provider implementation and transactional application services are follow-on work.

## Verification

The pure Java domain sources are intended to compile on Java 21. JUnit 5 tests cover KYB state transitions, pricing arithmetic, chargeback transitions, duplicate clearing references and allowlisted routing. Full Maven/Spring Boot and database migration execution must be run in an environment with Maven and PostgreSQL/Testcontainers available.
