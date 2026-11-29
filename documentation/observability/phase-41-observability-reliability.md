# Phase 41 — Enterprise Observability and Reliability Engineering

## Scope

Phase 41 adds operational telemetry for the Banking BFF, Redis, Kafka and OpenTelemetry Collector. It complements the existing Spring Actuator and Go metrics scrape targets.

## Components

- **Banking BFF metrics:** `GET /metrics` exports Prometheus text format with HTTP request counters, bounded route labels, status codes and request-duration histograms.
- **Redis exporter:** exports Redis health, memory and connected-client metrics on port 9121.
- **Kafka exporter:** exports broker and consumer-group lag metrics on port 9308.
- **OpenTelemetry Collector:** accepts OTLP/gRPC on 4317 and OTLP/HTTP on 4318, applies memory limiting and batching, and exposes collected metrics to Prometheus on 9464.
- **Prometheus:** scrapes the BFF, Redis exporter, Kafka exporter, OTel Collector and existing service targets.
- **Grafana:** provisions a platform-health dashboard for BFF availability, request rate, p95 latency, 5xx ratio, Kafka consumer lag and Redis memory/client metrics.
- **Alert rules:** includes BFF availability, 5xx ratio, p95 latency and exporter availability alerts.

## Local operation

Start the infrastructure and integration profile from the repository root:

```bash
docker compose up -d postgres redis kafka keycloak otel-collector prometheus grafana redis-exporter kafka-exporter
docker compose --profile integration up -d --build banking-bff kafka-event-bridge
```

Useful endpoints:

- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3001`
- Redis exporter: `http://localhost:9121/metrics`
- Kafka exporter: `http://localhost:9308/metrics`
- OTel Collector Prometheus exporter: `http://localhost:9464/metrics`
- Banking BFF metrics: `http://localhost:8091/metrics` (when BFF is running)

## Metric semantics and limitations

- BFF request metrics are in-memory and reset on process restart. Use them for operational trends, not billing or audit records.
- Route labels use Express route templates when available; unmatched routes use request paths. Avoid adding user IDs, account IDs, tokens or other unbounded values to labels.
- Histogram observations are retained in process memory with a bounded rolling sample window. They are suitable for a demo environment; for production, replace with a maintained Prometheus client library and validate histogram behavior under sustained load.
- Kafka exporter lag depends on consumer-group committed offsets and may not represent messages currently in-flight.
- The OTel debug exporter is intentionally retained for local troubleshooting. Production should use an authenticated, secured trace backend and controlled sampling.
- Default compose credentials and plaintext Kafka are development-only.

## Reliability runbook

1. If `up{job="banking-bff"}` is zero, check BFF container health/logs, port 8091 and Redis readiness.
2. If Redis exporter is down, verify Redis health and `REDIS_PASSWORD` parity.
3. If Kafka exporter is down, verify Kafka broker health and `kafka:29092` reachability.
4. If consumer lag rises, inspect bridge logs and DLQ topics before restarting consumers; do not reset offsets without an incident decision.
5. If p95 latency rises, inspect BFF upstream timings and downstream service saturation; correlate with trace IDs where instrumentation is present.
6. If OTel metrics disappear, verify OTLP receiver endpoints and collector memory-limit logs.

## Verification status

Static configuration and JSON/YAML parsing are part of the phase validation. Docker images, live Prometheus scrapes, Grafana provisioning, alert firing, and sustained load behavior require a Docker-enabled runtime and have not been represented as verified by static checks.
