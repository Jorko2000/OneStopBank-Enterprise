#!/usr/bin/env python3
"""Static integrity checks for the OneStopBank portfolio repository."""
from pathlib import Path
import json
import sys
import xml.etree.ElementTree as ET

try:
    import yaml
except ImportError:
    print("PyYAML is required: python -m pip install pyyaml")
    sys.exit(2)

ROOT = Path(__file__).resolve().parents[1]
errors = []
counts = {"pom": 0, "json": 0, "yaml": 0}

for path in ROOT.rglob("pom.xml"):
    try:
        ET.parse(path)
        counts["pom"] += 1
    except Exception as exc:
        errors.append(f"{path.relative_to(ROOT)}: {exc}")

for path in ROOT.rglob("*.json"):
    if any(part in {"node_modules", "target", "dist", "build"} for part in path.parts):
        continue
    try:
        json.loads(path.read_text(encoding="utf-8"))
        counts["json"] += 1
    except Exception as exc:
        errors.append(f"{path.relative_to(ROOT)}: {exc}")

for path in [*ROOT.rglob("*.yml"), *ROOT.rglob("*.yaml")]:
    if any(part in {"node_modules", "target", "dist", "build", "templates"} for part in path.parts):
        continue
    if path.exists():
        try:
            list(yaml.safe_load_all(path.read_text(encoding="utf-8")))
            counts["yaml"] += 1
        except Exception as exc:
            errors.append(f"{path.relative_to(ROOT)}: {exc}")

required = [
    "README.md", "docker-compose.yml", ".env.example",
    "documentation/phase-31-production-readiness.md",
    "documentation/phase-32-final-delivery.md",
    "documentation/phase-36-unified-frontend-integration.md",
    "api-contracts/banking-bff-openapi.yaml",
    "applications/backend/go/fraud-stream-consumer/internal/analytics/graph.go",
]
for rel in required:
    if not (ROOT / rel).is_file():
        errors.append(f"Missing required file: {rel}")

if errors:
    print("STATIC VALIDATION FAILED")
    print("\n".join(f"- {e}" for e in errors))
    sys.exit(1)

print("STATIC VALIDATION PASSED")
print(f"Validated Maven POM files: {counts['pom']}")
print(f"Validated JSON files: {counts['json']}")
print(f"Validated YAML files: {counts['yaml']}")
