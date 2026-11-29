# Keycloak production hardening checklist

The checked-in `realm-onestopbank.json` is a local development import. It uses localhost redirect URIs and is not a production realm export. Do not promote it unchanged.

## Required production settings

- Terminate TLS at a trusted ingress and configure Keycloak with a fixed public HTTPS hostname; disable direct public HTTP access.
- Use a dedicated Keycloak database and database identity, not the shared application database user.
- Set `sslRequired` to `external` or stricter after validating proxy/TLS configuration.
- Replace every localhost redirect URI and web origin with exact HTTPS origins. Avoid wildcard redirect URIs.
- Keep browser clients public with Authorization Code + PKCE S256; disable implicit and direct-access grants.
- Create separate confidential service clients with service accounts and least-privilege roles. Inject client secrets from a secret manager; never commit them to realm JSON or `.env` files.
- Enable brute-force detection, MFA for privileged users, password policy, session limits and administrator event logging.
- Restrict admin console access to a management network and use separate named administrator accounts.
- Configure backups, restore drills, key rotation, realm export review and security update cadence.
- Validate issuer, audience and signature on every resource server. Configure each API's accepted audience explicitly.

## Role model

- `CUSTOMER`: customer-owned account and payment operations only.
- `BANK_OPERATOR`: customer support and read-only operational investigation where permitted.
- `OPERATIONS_ANALYST`: payment investigation and controlled replay.
- `RISK_ANALYST`: fraud review and risk case decisions.
- `COMPLIANCE_OFFICER`: compliance investigation and screening decisions; not payment replay authority.
- `ADMINISTRATOR`: platform administration, subject to separation-of-duties controls.

Role membership is not a substitute for resource ownership checks. Customer endpoints must compare the authenticated subject with the persisted owner of the requested resource.
