# Phase 25 — Integrated multi-engine risk orchestration

## Delivered

### Java transaction service calls both risk engines

`RiskClient` now invokes:
1. Go Risk Engine: `POST /v1/risk/evaluate` for synchronous deterministic policy checks.
2. Python Fraud Intelligence: `POST /v1/fraud/score` for behavioral history analysis.

The transaction is evaluated by both engines before the Java orchestration service can approve it for ledger posting.

### Combined decision policy

- Combined numeric score is the maximum of the Go and Python scores.
- Decision is the most restrictive response using this order:
  `REJECT/REJECTED` > `MANUAL_REVIEW` > `STEP_UP_AUTH` > `APPROVE`.
- Unknown decision values fail closed to `MANUAL_REVIEW`.
- Reason codes from both engines are combined; Python reasons are prefixed `behavioral:`.
- The combined engine versions and policy marker are written through the existing risk decision audit and transactional outbox.

The current policy deliberately does not average scores: a lower-risk engine cannot dilute a higher-risk result.

### Reliability and idempotency

The Python fraud store now persists the exact original risk result alongside each observed transaction. A retry with the same transaction identity and same customer, amount and currency returns the original decision rather than counting the transaction twice or producing a different response. Reusing the transaction ID with conflicting core data returns HTTP 409.

If either risk engine is unavailable or returns an invalid response, the Java integration fails closed by raising an error; it does not proceed to ledger posting on a partial risk result. Production should add bounded timeouts, circuit breakers, service authentication and a governed fallback policy.

### Configuration

Transaction service:
- `RISK_SERVICE_URL` — Go risk engine URL, default `http://localhost:8081`.
- `FRAUD_SERVICE_URL` — Python fraud service URL, default `http://localhost:8001`.

Python service:
- `FRAUD_DB_PATH`
- `FRAUD_HIGH_VALUE_MINOR`
- `FRAUD_DAILY_CUMULATIVE_MINOR`
- `FRAUD_STRUCTURING_MIN_COUNT`

### Audit and event flow

The existing `RiskDecisionRecorder` persists the combined score, decision, reasons, model/policy versions and a transactional outbox event. Downstream consumers can receive the same combined risk decision already used by the transfer orchestrator.

## Important limitations

- The Python service currently has a local SQLite store, not a horizontally scalable production event-time store.
- Java's RiskClient call is synchronous and does not yet set explicit per-client timeout/circuit-breaker configuration.
- Customer country and other sensitive context are not inferred from browser inputs. A trusted gateway/device intelligence integration is required before relying on those signals.
- Go and Python engines use separate rules and versioning; a formal model/policy governance process is still required.
- This is an explainable decision-support baseline, not trained ML or proof of fraud.
- The Java transaction service and both risk engines were not integration-tested together in this environment.
