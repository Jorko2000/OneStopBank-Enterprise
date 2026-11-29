# Phase 73 — Deployment & CI/CD

## Delivered

- Corrected the treasury-service placement in the root Compose file: it is now a service, not an accidentally nested volume entry.
- Added `docker-compose.production.yml` with production-oriented port exposure overrides and secure required-secret interpolation for core credentials.
- Added `.env.production.example` with placeholders only.
- Added `scripts/deploy-preflight.sh` to validate the merged Compose configuration and, when installed, lint Helm and render Kustomize manifests.
- Added `.github/workflows/deployment-validation.yml` to validate Compose, YAML/JSON syntax, Kustomize, Helm and build all eleven existing Dockerfile contexts without publishing images.

## Local preflight

1. Copy `.env.production.example` to `.env.production`.
2. Replace every placeholder using a secret manager or locally generated high-entropy values. Do not commit `.env.production`.
3. Run `ENV_FILE=.env.production ./scripts/deploy-preflight.sh`.
4. Inspect the rendered configuration before any deployment.

The production Compose overlay is a hardening starting point, not a complete production deployment. It intentionally removes host port publishing from internal services. A real deployment must provide a TLS-terminating ingress/reverse proxy, durable managed database and Kafka services, network segmentation, backups, secret rotation and environment-specific identity configuration.

## CI/CD behavior

The new GitHub Actions workflow performs configuration validation and Docker image build smoke checks. It does not push images, deploy to a cluster, or run live integration tests. Existing release-image publishing remains a separate tagged-release workflow.

## Known deployment caveats

- The Compose stack contains local-development defaults in its base file; production overrides require secrets but operators must review every service's environment and exposed ports before use.
- Some service URLs in the integration profile still use `host.docker.internal`; these need explicit service DNS/network configuration for a fully container-native deployment.
- Keycloak production mode requires correctly configured hostname, TLS/edge proxy and external database settings; this overlay is not sufficient by itself.
- Terraform plans, cloud credentials, Kubernetes cluster deployment and rollback were not executed in this environment.
- Docker, Helm and kubectl runtime validation depends on the CI runner or operator environment. A successful syntax/configuration check does not prove runtime readiness.
