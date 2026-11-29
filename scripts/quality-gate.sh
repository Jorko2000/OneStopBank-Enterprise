#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
python scripts/validate-project.py
python testing/contract/validate_contracts.py
(
  cd applications/backend/node/banking-bff
  npm install
  npm test
  npm run build
)
(
  cd applications/frontend/javascript-customer
  npm install
  npm test
)
(
  cd applications/frontend/react-customer
  npm install
  npm run typecheck
  npm run typecheck
)
(
  cd applications/backend/java/account-service
  mvn test
)
