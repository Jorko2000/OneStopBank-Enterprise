# Phase 22 — AML & KYC compliance foundation

## Delivered

### New Spring Boot compliance service

- Service: `applications/backend/java/compliance-service`
- Port: `8087`
- PostgreSQL persistence with Flyway migration V1.
- Keycloak JWT validation and realm-role mapping.
- Compliance API access restricted to COMPLIANCE_OFFICER and ADMINISTRATOR.

### KYC workflow

- Create customer KYC profiles in PENDING state.
- Record legal name, country code, optional date of birth and evidence reference.
- Compliance reviewers can set VERIFIED, REJECTED or EXPIRED and assign LOW, MEDIUM
  or HIGH risk rating.
- Reviewer subject and timestamp are persisted.

### Rule-based AML transaction monitoring

`POST /api/v1/compliance/monitoring/transactions`

- HIGH_VALUE_TRANSACTION when amount reaches configurable minor-unit threshold.
- KYC_NOT_VERIFIED when profile is missing or not VERIFIED.
- HIGH_CUSTOMER_RISK_RATING when the KYC profile carries HIGH risk.
- Source event ID has a unique database constraint for idempotency.
- Alert severity, status, rule codes, reviewer, rationale and timestamps are persisted.

### Alert investigation and audit

- List open, under-review and escalated alerts.
- Assign for review, escalate, close as false positive, or close as reported.
- Closed alerts cannot be reopened through the current workflow.
- Every KYC/AML action is written to a compliance audit table.

### Screening integration boundary

`POST /api/v1/compliance/screening` deliberately returns `NOT_CONNECTED` and
`requiresHumanReview=true`. No sanctions or PEP data provider is configured. This
is not a screening clearance and must not be interpreted as a positive or negative
match result.

### Angular compliance workspace

- New `/compliance` route.
- Compliance-specific frontend route guard.
- AML alert investigation and rationale controls.
- KYC profile list.
- Navigation shown only to compliance officers and administrators.

## Local operation

- Compliance service: `http://localhost:8087`
- Angular admin: `http://localhost:4200/compliance`
- Set `AML_HIGH_VALUE_THRESHOLD_MINOR` to adjust the high-value threshold.
- Start with `docker compose up -d --build compliance-service`.

## Important limitations

This is an engineering foundation and illustrative rules baseline, not a complete AML
program or regulatory compliance determination. Monitoring is exposed as an authenticated
compliance endpoint; it is not yet consuming Kafka transaction events automatically.
No sanctions/PEP/adverse-media provider, beneficial ownership workflow, document
verification provider, geographic-risk reference data, structuring detection, case
assignment/SLA engine, SAR/STR filing integration, or regulatory reporting format is
implemented. KYC evidence is represented by a reference string only; documents are not
stored. Production requires secure service-to-service identity, least-privilege access,
data retention/deletion policy, encryption, audit immutability, jurisdiction-specific
legal review, and independent validation of monitoring rules.
