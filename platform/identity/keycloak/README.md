# Keycloak identity configuration

The `onestopbank` realm is imported automatically by the local Keycloak container.
It defines two public browser clients using Authorization Code Flow with PKCE:
- `onestopbank-angular-admin` — `http://localhost:4200`
- `onestopbank-react-customer` — `http://localhost:5173`

The clients use exact local redirect origins and do not enable implicit flow or
direct access grants. Configure separate confidential clients for backend
service-to-service access before production.

Local admin console: http://localhost:8180 (bootstrap admin credentials come
from `KEYCLOAK_ADMIN` and `KEYCLOAK_ADMIN_PASSWORD` in `.env`).

Do not use the local development credentials or HTTP configuration in production.
Before deployment, use HTTPS, managed secrets, strict redirect URIs, MFA policy,
brute-force protection, backup/restore, and a hardened Keycloak database.
