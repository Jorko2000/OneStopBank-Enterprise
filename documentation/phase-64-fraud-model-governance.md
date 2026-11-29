# Phase 64 — Fraud Model Governance & Monitoring

## Objective
Introduce an auditable model lifecycle and a feedback loop for delayed fraud labels, building on the offline model comparison and model registry foundations from Phase 63.

## Model lifecycle
Models are registered as `CANDIDATE`, then may be promoted to `CHALLENGER` or `CHAMPION`. Promoting a new champion archives the prior champion in the same SQLite transaction. A rollback restores an eligible prior version as champion and archives the current champion. Each action records actor, reason and UTC timestamp.

## Prediction monitoring
The prediction log stores a unique prediction ID, model version, probability and binary predicted label. Delayed ground-truth labels are write-once. Monitoring calculates precision, recall and F1 only for labeled predictions; unlabeled observations remain visible in the total prediction count.

## API security
Governance endpoints require `FRAUD_GOVERNANCE_API_KEY` and the `X-Governance-Key` header. The service fails closed when the secret is not configured. This is a service-level credential for the demo, not a replacement for production OIDC scopes, maker-checker governance, secret rotation or centralized authorization.

## API surface
See `applications/backend/python/fraud-ml-service/README_GOVERNANCE.md` for endpoint contracts and configuration.

## Validation
The fraud service pytest suite covers registration, promotion, champion replacement, rollback, audit history, delayed-label metrics, duplicate-label rejection and probability validation. The complete suite passed in the local environment (23 tests).

## Limitations
SQLite is a single-node reference store. Traffic splitting, champion/challenger live routing, automatic promotion, calibration monitoring, population drift scheduling, Keycloak user-level authorization and production-grade HA are not implemented. The model registry does not prove that an artifact is safe or compatible; production promotion must verify signatures, hashes, feature schemas, evaluation gates and approvals before deployment.
