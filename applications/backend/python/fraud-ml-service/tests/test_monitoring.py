import pytest
from app.monitoring import population_stability_index


def test_identical_populations_have_zero_psi():
    values = [float(i) for i in range(100)]
    assert population_stability_index(values, values) == 0.0


def test_shifted_population_has_positive_psi():
    reference = [float(i) for i in range(100)]
    current = [float(i + 50) for i in range(100)]
    assert population_stability_index(reference, current) > 0


def test_invalid_population_is_rejected():
    with pytest.raises(ValueError):
        population_stability_index([1.0], [1.0, 2.0])
    with pytest.raises(ValueError):
        population_stability_index([1.0, float("nan")], [1.0, 2.0])


def test_invalid_bucket_count_is_rejected():
    with pytest.raises(ValueError):
        population_stability_index([1.0, 2.0], [1.0, 2.0], buckets=1)


def test_metrics_endpoint_and_protected_drift_endpoint(monkeypatch, tmp_path):
    from fastapi.testclient import TestClient
    monkeypatch.setenv("FRAUD_GOVERNANCE_API_KEY", "phase65-test-secret")
    monkeypatch.setenv("FRAUD_GOVERNANCE_DB", str(tmp_path / "governance.db"))
    from app.main import app
    client = TestClient(app)
    metrics = client.get("/metrics")
    assert metrics.status_code == 200
    assert b"fraud_http_requests_total" in metrics.content
    denied = client.post("/v1/fraud/monitoring/drift", json={"feature":"amount_minor", "reference":[1,2,3], "current":[2,3,4]})
    assert denied.status_code == 401
    accepted = client.post("/v1/fraud/monitoring/drift", headers={"X-Governance-Key":"phase65-test-secret"},
                           json={"feature":"amount_minor", "reference":[1,2,3,4], "current":[2,3,4,5]})
    assert accepted.status_code == 200
    assert accepted.json()["band"] in {"LOW", "MODERATE", "HIGH"}
