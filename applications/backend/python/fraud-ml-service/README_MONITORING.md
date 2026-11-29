# Phase 65 — Fraud monitoring and MLOps observability

## Prometheus
The service exposes `/metrics` in Prometheus exposition format. Instrumentation includes:

- `fraud_predictions_total{engine,decision}` — rules and experimental ML scoring outcomes.
- `fraud_http_requests_total{method,route,status}` — request counts, using route templates to avoid path-ID cardinality.
- `fraud_http_request_duration_seconds` — request latency histogram.
- `fraud_model_active{version,role}` — reserved gauge for deployment automation to publish active model state.
- `fraud_feature_population_stability_index{feature}` — latest PSI value submitted for a feature.

The active-model gauge is intentionally not populated from the local model registry because registry status and the actual serving artifact are not yet transactionally coupled.

## Drift diagnostic
`POST /v1/fraud/monitoring/drift` requires the Phase 64 `X-Governance-Key` credential. It accepts bounded reference/current numeric samples and calculates Population Stability Index using reference-quantile bins. Response bands are LOW (<0.10), MODERATE (<0.20) and HIGH (>=0.20). These are generic screening thresholds, not universal acceptance criteria; tune per feature and business process. Avoid sending raw customer identifiers or sensitive data in feature names or samples.

## Prometheus scrape example

```yaml
scrape_configs:
  - job_name: onestopbank-fraud
    metrics_path: /metrics
    static_configs:
      - targets: ["fraud-ml-service:8000"]
```

## Grafana dashboard
Import `observability/grafana/dashboards/fraud-ml-monitoring.json`. Panels cover scoring volume, request latency, HTTP error rates and latest feature PSI. Alert rules are in `observability/prometheus/rules/fraud-ml-alerts.yml`.

## Limitations
Metrics are process-local; use Prometheus scraping and service replicas carefully. For horizontally scaled deployments, aggregate across targets in PromQL. The drift endpoint currently accepts diagnostic samples rather than reading a governed streaming feature store. Delayed-label quality remains in the Phase 64 governance store. No automated model promotion or payment decline is triggered by these metrics.

## Phase 66 serving metrics
Governed online inference exposes `fraud_model_serving_requests_total`, `fraud_model_serving_duration_seconds` and `fraud_model_cache_entries`. Labels are limited to model version, serving role and outcome; do not add customer or transaction identifiers.
