# Initial Threat Model

## Assets
Customer PII, credentials, account metadata, ledger records, payment instructions,
service credentials, signing keys and audit records.

## Threats
- Credential stuffing and account takeover
- Broken object-level authorization
- Replay and duplicate payment requests
- Privilege escalation by internal users
- Secret leakage in logs or CI
- Event spoofing or schema abuse
- Denial of service and resource exhaustion
- Dependency and container supply-chain compromise

## Baseline mitigations
MFA, OIDC, least privilege, tenant/customer authorization checks, idempotency,
rate limits, request validation, mTLS for service traffic, secret managers,
encryption, audit logging, dependency scanning, signed artifacts and incident response.

This is an initial educational threat model, not a compliance certification.
