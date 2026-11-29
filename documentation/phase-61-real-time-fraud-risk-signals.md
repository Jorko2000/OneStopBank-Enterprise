# Phase 61 — Real-time fraud risk signals and explainable decisions

## Scope
This phase extends the existing FastAPI fraud-intelligence service's observed-transaction feature store with beneficiary familiarity, transaction channel and IP-country context. The service continues to derive velocity and history signals from its own persisted observations; callers cannot submit rolling counters.

## New request attributes
- `beneficiary_id`: optional beneficiary reference, stored as a reference only.
- `channel`: `WEB`, `MOBILE`, `BRANCH` or `API`; defaults to `WEB`.
- `ip_country_code`: optional two-letter country code representing the observed network origin.

## New explainable rules
- `new_beneficiary`: beneficiary has not previously appeared in the customer's observed transaction history.
- `ip_country_change_from_prior_activity`: observed IP country differs from the latest prior non-null IP country.
- `origin_ip_country_mismatch`: declared transaction country and IP country differ.

The rules add transparent weights to the existing deterministic risk score and emit reason codes. These are risk indicators, not findings of fraud, legal conclusions or automatic adverse-action decisions. The API retains `decisionSupportOnly: true`.

## Idempotency
A repeated transaction ID returns the original stored decision only when the core request fingerprint matches, including beneficiary, channel and IP-country fields. Reuse with changed data returns HTTP 409.

## Persistence and limitations
The existing SQLite demo feature store is extended additively with backward-compatible columns. It remains a local reference implementation; production deployment should use a managed relational store, retention controls, encryption, access auditing and partitioning. IP-country mismatch can be noisy due to VPNs, roaming, proxies and data quality. Country codes and beneficiary IDs must be sourced from trusted upstream systems. No trained ML model, device fingerprinting SDK, sanctions screening, geolocation lookup or production model governance is introduced here.

## Validation
Tests cover new-beneficiary detection, IP-country change and mismatch, channel validation, and idempotency conflicts when beneficiary data changes, alongside the pre-existing velocity, cumulative-value and duplicate-event tests.
