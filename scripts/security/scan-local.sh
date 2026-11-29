#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
command -v trivy >/dev/null || { echo "trivy is required" >&2; exit 127; }
trivy fs --scanners vuln,misconfig,secret --severity HIGH,CRITICAL --exit-code 1 "$ROOT"
