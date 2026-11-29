# Phase 13 — Quality gates and release engineering

## Delivered
- Maven descriptor repair: removed literal `\\n` text that made the
  Micrometer dependency section invalid XML.
- Low-volume k6 transfer smoke scenario with explicit authentication and
  test-account requirements.
- Scheduled and pull-request CodeQL analysis, dependency review and Gitleaks.
- Tag-driven GHCR image publishing for the six backend services.
- Starter Prometheus alert rules for core-service availability, HTTP 5xx
  ratio and JVM heap pressure.

## Release flow
1. Merge reviewed changes to `main`; the platform CI workflow runs.
2. Review CodeQL, dependency review and secret-scan findings.
3. Create a semantic version tag such as `v1.2.0`.
4. The image workflow builds and publishes tagged and commit-SHA images.
5. Update the image tags in the deployment values/manifest through a
   reviewed Git change; Argo CD reconciles the desired state.
6. Verify readiness, business smoke tests, error rate and ledger invariants.
7. Promote to the next environment only after the release gate passes.

## Rollback procedure
1. Stop promotion and record the release tag, commit SHA and incident time.
2. Revert the GitOps image-tag change to the last known-good immutable SHA.
3. Let Argo CD reconcile; do not manually edit live resources unless the
   incident commander authorizes an emergency action.
4. Verify readiness and execute a controlled transfer smoke test with
   dedicated test accounts.
5. Reconcile ledger entries and outbox/event processing before closing.
6. Preserve logs, traces, audit records and the failed image digest.

## Financial-system release safeguards
- Never roll back database schema changes blindly. Prefer backward-compatible
  expand/migrate/contract migrations and a forward fix for destructive changes.
- Do not replay financial events without checking idempotency and ledger state.
- Do not use production accounts or real customer tokens in performance tests.
- Image tags are convenient labels; deploy immutable digests in production.
- Keep secrets in a managed secret store; the repository contains templates only.

## Current limitations
- The k6 test requires a valid token and pre-existing accounts; it is not a
  complete end-to-end environment bootstrap.
- The GHCR workflow publishes images but does not automatically rewrite
  GitOps manifests or promote environments.
- CodeQL language support and build-mode compatibility must be confirmed
  against the actual repository contents in GitHub Actions.
- Alert thresholds are starter values, not approved production SLOs.
- This phase does not claim a successful full build or runtime integration test.
