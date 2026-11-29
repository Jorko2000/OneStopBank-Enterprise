# Phase 66 — Governed model serving

## Endpoints
- `GET /v1/fraud/serving/health`: reports whether a governed CHAMPION exists and which CHALLENGER is configured.
- `POST /v1/fraud/serving/score`: scores with the current CHAMPION, persists a prediction record, and optionally runs the CHALLENGER in shadow mode.

Both endpoints use the Phase 64 governance registry. Register model artifacts using paths inside `FRAUD_ARTIFACT_ROOT` (defaults to this service's `artifacts/` directory). Artifact path traversal is rejected. A registered model must have a feature schema compatible with `app.ml.features.FEATURE_NAMES`.

## Serving behavior
- Champion is the only model returned as the authoritative score.
- Challenger inference is observational only; it never changes the champion response or a payment decision.
- Loaded artifacts are cached in a bounded process-local LRU cache and reloaded when file modification time changes.
- Prediction records are persisted to the existing governance SQLite store for delayed-label evaluation.
- Prometheus metrics record request counts, latency and cache size without customer IDs or transaction IDs as labels.

## API example
```json
{
  "amount_minor": 125000,
  "transactions_last_hour": 2,
  "transactions_last_5m": 1,
  "cumulative_amount_24h_minor": 300000,
  "new_device": false,
  "new_beneficiary": true,
  "country_changed": false,
  "ip_country_mismatch": false,
  "channel": "MOBILE"
}
```

## Operational safeguards and limitations
The endpoint is decision-support only. It does not authorize, decline, reserve or execute payments. Challenger is not traffic-split and no automatic promotion occurs. Registry and prediction storage remain SQLite demo components; the cache is process-local. Model artifacts must be trusted, because joblib deserialization can execute code. Deploy only artifacts from a controlled build/signing pipeline, restrict filesystem access, and use an authenticated service identity at the gateway. Synthetic model metrics are not evidence of production accuracy.
