# Phase 26 — Centralized Fraud Case Management

## Delivered

- A dedicated `fraud_cases` record is created automatically whenever AML monitoring creates an alert.
- Existing alerts encountered again are backfilled with a case if they do not already have one.
- Case queue and case-file endpoints expose case status, priority, assignee and chronological notes.
- Investigators can assign a case, escalate it, close it, and add investigation notes or evidence references.
- Case actions and note additions write compliance audit events.
- Optimistic locking protects concurrent case updates.
- Angular compliance workspace now includes an Investigation Cases tab, assignment, escalation/closure and note/evidence capture.
- Keycloak compliance role guard and service-level `COMPLIANCE_OFFICER` / `ADMINISTRATOR` restriction continue to protect the workspace.

## API

- `GET /api/v1/compliance/cases`
- `GET /api/v1/compliance/cases/{id}`
- `POST /api/v1/compliance/cases/{id}/assign` — `{ "investigatorSubject": "..." }`
- `POST /api/v1/compliance/cases/{id}/status` — `{ "status": "ESCALATED", "rationale": "..." }`
- `POST /api/v1/compliance/cases/{id}/notes` — `{ "noteType": "INVESTIGATION", "content": "..." }`

Case statuses: `NEW`, `IN_PROGRESS`, `ESCALATED`, `CLOSED`.
Note types: `INVESTIGATION`, `EVIDENCE_REFERENCE`, `DECISION`.
Priorities are derived from AML alert severity: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.

## Important limitations

- Investigator assignment currently accepts a Keycloak subject string but does not yet verify that the subject belongs to an active user with a specific investigator role.
- Notes are append-only through the API, but evidence is stored as a reference string, not uploaded or cryptographically sealed evidence.
- Case queue returns the latest 200 cases; pagination and SLA queues are future work.
- Case close is a workflow marker and does not itself close the linked AML alert or submit a regulatory report.
- This is an operational workflow baseline, not a complete regulatory case-management product.
- Java compilation, database migration execution and Angular production build were not available in this environment.
