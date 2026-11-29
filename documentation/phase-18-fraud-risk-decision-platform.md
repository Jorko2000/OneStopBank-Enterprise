# Phase 18 — Fraud and risk decision platform

## What changed

- The Go risk engine now evaluates a versioned, deterministic policy using amount,
  currency, device recognition, session age, transaction velocity, failed attempts,
  and country-change signals.
- Responses include a bounded 0–100 score, an explicit decision, reason codes,
  model version, and policy version.
- The Python FastAPI fraud-intelligence endpoint exposes the same explainable baseline
  as a standalone scoring service. It validates inputs, rejects unknown fields, and
  returns a probability-style score plus reason codes.
- The customer transfer request accepts an optional opaque `deviceId` token (maximum
  128 characters). The transaction orchestrator forwards it to the Go risk engine.
  Do not send raw device fingerprints or other directly identifying device data.

## Decision policy

- Score below 40: `APPROVE`
- Score 40–69: `STEP_UP_AUTH`
- Score 70–100: `MANUAL_REVIEW`

The score starts at 5. Rules add risk points for large amounts (+35), non-EUR currency
(+10), unrecognized device (+20), very recent session (+15), at least five transactions
in an hour (+20), at least three failed attempts in an hour (+25), and a country change
(+20). The score is capped at 100.

## Important limitations

This is an explainable engineering baseline, not a trained or calibrated fraud model.
Velocity, session, country and device-known values must come from trusted server-side
telemetry in a production system; they must not be accepted as authoritative client
claims. The current transaction-service integration forwards only an optional opaque
device token; it does not yet populate velocity or geolocation signals. The Go engine
currently evaluates its local policy and does not call the Python scorer. A production
rollout needs feature-store/event ingestion, online velocity counters, model governance,
threshold backtesting, drift monitoring, analyst feedback, false-positive measurement,
privacy review, and a fail-safe policy for scoring-service outages.

Do not use this baseline alone to decline customers or make regulated credit decisions.
