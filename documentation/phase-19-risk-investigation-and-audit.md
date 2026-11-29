# Phase 19 — Risk investigation case files and durable decision audit

## Delivered

- Every successful risk evaluation in the transaction orchestration flow is recorded
  in PostgreSQL with transfer ID, decision, score, reason codes, model version,
  policy version, and evaluation timestamp.
- Added Flyway migration `V6__create_risk_decision_audit.sql` with a score constraint
  (0–100), transfer foreign key, and transfer/time index.
- Added a risk analyst case-file endpoint:
  `GET /api/v1/operations/risk-reviews/{id}/case-file`
- Case files combine the transfer snapshot, chronological risk-decision history,
  and chronological human review actions.
- Access is restricted to risk analysts, administrators, and compliance officers.
- Existing review decisions continue to require an explicit APPROVE/REJECT decision
  and a written rationale.

## API response structure

The case-file response contains:
- `transfer`: transaction state, amount, currency, customer/account references, and risk summary.
- `riskHistory`: score, decision, reason codes, model/policy versions, evaluation time.
- `analystActions`: reviewer subject, human decision, rationale, and timestamp.

## Operational notes and limitations

This phase creates durable decision history and a backend investigation view. It does
not yet implement Kafka streaming, a dedicated Angular case-file screen, model drift
dashboards, feature-store ingestion, or automated analyst assignment. Reason codes are
stored as a comma-separated string; a future schema version should use JSONB or a
normalized child table. Risk evaluation and audit persistence are currently separate
service-level repository operations rather than a single transaction spanning the
external risk call. A production design should use an outbox or equivalent event
publication pattern for reliable downstream streaming.

The API is an operational investigation aid, not an autonomous fraud adjudication
system. Human decisions should remain attributable and reviewable.
