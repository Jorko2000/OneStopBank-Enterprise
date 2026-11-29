# Compliance Service

Spring Boot service for KYC workflow, rule-based AML monitoring, alert case management,
and compliance audit history. Port 8087.

All API routes require a Keycloak bearer token and COMPLIANCE_OFFICER or ADMINISTRATOR
realm role. Monitoring endpoint is currently role-protected for controlled/manual event
ingestion; configure a dedicated service identity before allowing machine-to-machine calls.

## Endpoints

- `POST /api/v1/compliance/kyc` — create pending KYC profile.
- `GET /api/v1/compliance/kyc` — list profiles.
- `POST /api/v1/compliance/kyc/{customerId}/review` — verify/reject/expire and set risk rating.
- `POST /api/v1/compliance/monitoring/transactions` — idempotent event-based rule monitoring.
- `GET /api/v1/compliance/alerts` — open, in-review and escalated alerts.
- `POST /api/v1/compliance/alerts/{id}/review` — update alert workflow with rationale.
- `POST /api/v1/compliance/screening` — explicit not-connected response until an external provider is configured.
- `GET /api/v1/compliance/audit/{type}/{id}` — target audit history.

## AML rule baseline

- Amount at/above `AML_HIGH_VALUE_THRESHOLD_MINOR` -> HIGH_VALUE_TRANSACTION.
- Missing or non-VERIFIED KYC -> KYC_NOT_VERIFIED.
- HIGH KYC risk rating -> HIGH_CUSTOMER_RISK_RATING.
- Severity is deterministic and explainable.

This is a demonstration rules engine, not a complete AML program, regulatory determination,
or substitute for jurisdiction-specific legal/compliance review. It does not include
sanctions/PEP lists, beneficial-owner verification, adverse media, suspicious activity
report submission, cash structuring detection, or a trained model. Screening returns
NOT_CONNECTED and requires human review; it must never be interpreted as a clean result.
