# Phase 30 — Graph Findings to Fraud Investigation Cases

## Delivered

- Added compliance endpoint `POST /api/v1/compliance/graph-findings`.
- Endpoint is protected by the existing COMPLIANCE_OFFICER / ADMINISTRATOR controller policy and records the authenticated actor.
- Validates finding identity, pattern, score, currency, positive aggregate amount, account list, reason codes and transfer count.
- Maps score to case priority: HIGH (70+), MEDIUM (40–69), LOW (0–39).
- Uses a SHA-256-derived stable source-event key so repeated submissions of the same finding resolve to the existing AML alert and case.
- Creates an AML alert and fraud case in the same service transaction, and adds an initial INVESTIGATION note containing the graph evidence and explicit heuristic caveat.
- Writes audit entries for graph finding ingestion and case creation.
- Angular transaction-network findings now include a Create / open investigation case action. The existing Fraud Cases workspace can then display, assign, annotate and progress the case.

## API contract

`POST /api/v1/compliance/graph-findings`

Request fields: `findingId`, `pattern`, `riskScore`, `currency`, `totalAmountMinor`, `accounts`, `reasons`, `observedTransfers`.

Response: existing `FraudCaseView` contract.

## Transactional and idempotency behavior

The alert, case, initial evidence note and audit entries are persisted inside the compliance service transaction. The stable alert source key provides application-level deduplication for repeated submissions. Database uniqueness on `aml_alerts.source_event_id` remains the final concurrency guard; concurrent duplicate requests may race and one may receive a database conflict, so callers should retry by reloading the case queue.

## Limitations

- The Angular client submits a finding when an authorized analyst explicitly clicks the action; graph findings are not automatically sent across services.
- This endpoint uses the existing human-user Keycloak bearer token and compliance controller authorization, not a dedicated service identity.
- Account IDs are included in the case evidence; access must remain restricted to authorized compliance personnel.
- Graph evidence is a point-in-time snapshot and does not yet include a replayable full transaction path or source event references.
- No automated freezes, rejections, SAR submissions or regulatory decisions are triggered.
