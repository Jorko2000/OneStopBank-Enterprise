#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
ENV_FILE="${ENV_FILE:-.env.production}"
if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing $ENV_FILE. Copy .env.production.example and populate secrets securely." >&2
  exit 2
fi
for tool in docker; do
  command -v "$tool" >/dev/null || { echo "Required command not found: $tool" >&2; exit 2; }
done
docker compose version >/dev/null
# Validate merged configuration and required secret interpolation before deployment.
docker compose --env-file "$ENV_FILE" -f docker-compose.yml -f docker-compose.production.yml \
  --profile integration --profile banking-products config --quiet
if command -v helm >/dev/null; then
  helm lint platform/helm/spring-service
else
  echo "WARN: helm not installed; chart lint skipped" >&2
fi
if command -v kubectl >/dev/null; then
  kubectl kustomize platform/kubernetes/base >/dev/null
else
  echo "WARN: kubectl not installed; Kustomize render skipped" >&2
fi
echo "Preflight passed. This validates configuration only; it does not deploy or prove runtime health."
