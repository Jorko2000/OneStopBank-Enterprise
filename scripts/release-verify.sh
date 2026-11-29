#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
PASS=0
WARN=0
run() {
  local label="$1"; shift
  printf '\n== %s ==\n' "$label"
  if "$@"; then PASS=$((PASS+1)); printf 'PASS: %s\n' "$label"
  else printf 'FAIL: %s\n' "$label"; return 1; fi
}
skip() { WARN=$((WARN+1)); printf 'NOT RUN: %s\n' "$1"; }
run "Project static validation" python3 scripts/validate-project.py
run "API contract validation" python3 testing/contract/validate_contracts.py
if command -v pytest >/dev/null 2>&1; then
  run "Fraud ML service tests" bash -lc 'cd applications/backend/python/fraud-ml-service && python3 -m pytest -q tests'
else skip "Fraud ML pytest suite (pytest unavailable)"; fi
if command -v node >/dev/null 2>&1; then
  run "Kafka event bridge tests" bash -lc 'cd applications/backend/node/kafka-event-bridge && node --test'
  run "Customer JavaScript tests" bash -lc 'cd applications/frontend/javascript-customer && npm test'
else skip "Node.js test suites (node unavailable)"; fi
if command -v go >/dev/null 2>&1; then
  run "Go reconciliation engine tests" bash -lc 'cd applications/backend/go/reconciliation-engine && go test ./...'
else skip "Go reconciliation tests (Go unavailable)"; fi
printf '\nRelease verification summary: %s checks passed; %s checks not run.\n' "$PASS" "$WARN"
printf 'This script does not replace Maven, frontend production builds, Docker, Kafka, Redis, PostgreSQL, Keycloak or Kubernetes integration tests.\n'
