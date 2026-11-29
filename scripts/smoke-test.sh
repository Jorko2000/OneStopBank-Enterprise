#!/usr/bin/env bash
set -euo pipefail

BASE="${BASE_URL:-http://localhost}"
ANALYTICS="${ANALYTICS_URL:-http://localhost:8090}"
KEYCLOAK="${KEYCLOAK_URL:-http://localhost:8180}"

check() {
  local name="$1" url="$2"
  local code
  code="$(curl --silent --show-error --output /tmp/onestopbank-smoke-body \
    --write-out '%{http_code}' --max-time 5 "$url" || true)"
  if [[ "$code" == "200" ]]; then
    printf 'PASS %-24s %s\n' "$name" "$url"
  else
    printf 'FAIL %-24s HTTP %s (%s)\n' "$name" "${code:-no response}" "$url"
    return 1
  fi
}

check "Keycloak HTTP" "$KEYCLOAK/realms/onestopbank"
check "Fraud ML health" "$BASE:8001/health"
check "Fraud analytics health" "$ANALYTICS/health"
check "Ledger actuator health" "$BASE:8083/actuator/health"
check "Transaction actuator health" "$BASE:8084/actuator/health"
check "Payment actuator health" "$BASE:8086/actuator/health"
check "Compliance actuator health" "$BASE:8087/actuator/health"

echo "Smoke checks completed. Protected business APIs require a valid Keycloak access token."
