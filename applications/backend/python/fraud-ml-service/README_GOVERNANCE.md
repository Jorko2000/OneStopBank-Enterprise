# Phase 64 — Fraud model governance and monitoring

## Capabilities
- SQLite-backed model registry with candidate, challenger, champion, rejected and archived lifecycle states.
- Explicit promotion and rollback actions with actor, reason and timestamp audit records.
- Champion replacement archives the prior champion in the same database transaction.
- Prediction logging keyed by prediction ID, with delayed ground-truth labeling.
- Precision, recall and F1 computed only from predictions that have received labels.
- Governance REST endpoints protected by `FRAUD_GOVERNANCE_API_KEY` via `X-Governance-Key`.

## Endpoints
- `GET/POST /v1/fraud/governance/models`
- `POST /v1/fraud/governance/models/{version}/promote?challenger=true|false`
- `POST /v1/fraud/governance/models/{version}/rollback`
- `GET /v1/fraud/governance/audit`
- `POST /v1/fraud/governance/predictions`
- `POST /v1/fraud/governance/predictions/{prediction_id}/label`
- `GET /v1/fraud/governance/models/{version}/monitoring`

## Configuration
- `FRAUD_GOVERNANCE_DB`: SQLite path; defaults to `/tmp/onestopbank-fraud-governance.db`.
- `FRAUD_GOVERNANCE_API_KEY`: required secret for governance endpoints. If unset, governance endpoints fail closed with HTTP 401.

## Operational caveats
This is a single-node portfolio implementation. SQLite is not a substitute for a highly available production registry. The API key is a simple service credential, not user-level RBAC; production should use Keycloak/OIDC scopes, approval separation, secret rotation and a durable PostgreSQL registry. The service records prediction metadata and delayed labels but does not yet automatically intercept every scoring response. Monitoring metrics are retrospective classification metrics; no claims of live model quality or regulatory validation are made. Champion/challenger states are registry metadata; traffic splitting and automatic promotion are not implemented.
