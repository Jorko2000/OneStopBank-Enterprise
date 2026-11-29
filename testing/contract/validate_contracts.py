#!/usr/bin/env python3
"""Dependency-light checks for the shared event schema and OpenAPI contract."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
schema = json.loads((ROOT / "shared/events/banking-event.schema.json").read_text())
openapi_text = (ROOT / "api-contracts/banking-bff-openapi.yaml").read_text()
required = {"eventType", "subject", "aggregateId", "data"}
assert set(schema["required"]) == required, "event contract required fields changed"
assert schema["additionalProperties"] is False, "top-level event fields must be closed"
assert "ACCOUNT_BALANCE_CHANGED" in schema["properties"]["eventType"]["enum"]
for route in ("/health/live", "/api/v1/session", "/api/v1/proxy/{service}/{path}"):
    assert route in openapi_text, f"missing OpenAPI route: {route}"
print("CONTRACT CHECKS PASSED: event schema and required gateway routes")
