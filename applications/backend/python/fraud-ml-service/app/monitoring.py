"""Prometheus instrumentation and bounded drift diagnostics for fraud scoring."""
from __future__ import annotations

from prometheus_client import Counter, Histogram, Gauge, generate_latest, CONTENT_TYPE_LATEST

PREDICTIONS = Counter("fraud_predictions_total", "Fraud scoring requests", ["engine", "decision"])
REQUESTS = Counter("fraud_http_requests_total", "HTTP requests", ["method", "route", "status"])
LATENCY = Histogram("fraud_http_request_duration_seconds", "HTTP request duration", ["method", "route"], buckets=(.005,.01,.025,.05,.1,.25,.5,1,2.5,5,10))
MODEL_INFO = Gauge("fraud_model_active", "Whether a model version is active", ["version", "role"])
DRIFT_PSI = Gauge("fraud_feature_population_stability_index", "Latest submitted feature PSI", ["feature"])


def population_stability_index(reference: list[float], current: list[float], buckets: int = 10) -> float:
    """PSI with reference-quantile bins; small epsilon stabilizes empty buckets."""
    if len(reference) < 2 or len(current) < 2:
        raise ValueError("reference and current populations need at least two observations")
    if not 2 <= buckets <= 20:
        raise ValueError("buckets must be between 2 and 20")
    ref = sorted(float(x) for x in reference)
    cur = [float(x) for x in current]
    if any(not __import__('math').isfinite(x) for x in ref + cur):
        raise ValueError("population values must be finite")
    edges = [ref[min(len(ref)-1, int(i * len(ref) / buckets))] for i in range(1, buckets)]
    # Strictly increasing boundaries avoid zero-width quantile bins on repeated values.
    edges = sorted(set(edges))
    def proportions(values: list[float]) -> list[float]:
        counts = [0] * (len(edges) + 1)
        for value in values:
            index = 0
            while index < len(edges) and value > edges[index]: index += 1
            counts[index] += 1
        epsilon = 1e-6
        total = len(values) + epsilon * len(counts)
        return [(count + epsilon) / total for count in counts]
    p, q = proportions(ref), proportions(cur)
    return round(sum((a-b) * __import__('math').log(a/b) for a,b in zip(p,q)), 6)


def metrics_payload() -> tuple[bytes, str]:
    return generate_latest(), CONTENT_TYPE_LATEST

# Phase 66: governed inference telemetry. Avoid customer identifiers as labels.
from prometheus_client import Counter, Histogram, Gauge
SERVING_REQUESTS = Counter("fraud_model_serving_requests_total", "Governed model inference requests", ["model_version", "role", "outcome"])
SERVING_LATENCY = Histogram("fraud_model_serving_duration_seconds", "Governed model inference latency", ["model_version", "role"], buckets=(.005,.01,.025,.05,.1,.25,.5,1,2.5,5))
SERVING_CACHE = Gauge("fraud_model_cache_entries", "Number of loaded model artifacts in process")
