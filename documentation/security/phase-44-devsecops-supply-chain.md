# Phase 44 — Advanced Security and DevSecOps

## Scope

This phase adds reusable security deployment templates and CI supply-chain checks. It does not provision Vault, AWS Secrets Manager, Azure Key Vault, an External Secrets Operator, or a live cluster. Templates contain explicit placeholders and must be adapted to the target environment.

## Components

- **HashiCorp Vault:** `platform/security/vault/agent-injection-example.yaml` demonstrates Vault Agent Injector annotations and a Kubernetes service account. Configure Kubernetes auth, Vault policies, role bindings, KV paths, TLS, and audit devices before use.
- **External Secrets Operator:** `platform/security/external-secrets/external-secret-template.yaml` maps provider-side secret properties into a Kubernetes Secret. Configure a SecretStore/ClusterSecretStore with workload identity; do not store provider credentials in Git.
- **AWS EKS identity:** `platform/security/workload-identity/aws-service-account.yaml` is an IRSA service-account template. Bind an IAM role with only the required secret read permissions and configure the cluster OIDC provider.
- **Azure AKS identity:** `platform/security/workload-identity/azure-service-account.yaml` is a Workload Identity template. Configure the AKS OIDC issuer, federated credential, and least-privilege Key Vault role assignment.
- **Pod Security Standards:** `platform/security/policies/pod-security-standards.yaml` opts the namespace into the Kubernetes restricted profile. Existing workloads must be checked and adjusted before enforcing it.
- **Trivy:** `.github/workflows/supply-chain-security.yml` scans the repository for vulnerabilities, misconfigurations, and secrets, and uploads SARIF results.
- **SBOM:** the same workflow generates a CycloneDX JSON inventory and retains it as a workflow artifact for 30 days.

## Local scan

```bash
./scripts/security/scan-local.sh
```

The script requires Trivy installed locally. It returns a non-zero exit code for HIGH or CRITICAL findings. Review findings rather than suppressing them blindly.

## Required release controls

1. Pin third-party GitHub Actions to reviewed commit SHAs in a production repository.
2. Protect `main`, require code-owner review for `.github/workflows/**`, `platform/security/**`, and Terraform changes.
3. Use short-lived OIDC federation for cloud credentials; do not use long-lived cloud keys in GitHub secrets.
4. Generate an SBOM for every released image, not only the repository snapshot.
5. Sign each image digest with keyless Sigstore/Cosign and verify signatures before deployment.
6. Enforce image digest pinning, admission policy, provenance verification, and vulnerability thresholds in the cluster.
7. Rotate secrets, enable Vault/cloud audit logs, and test recovery procedures.

## Limitations and verification boundary

The workflow definitions and templates are repository assets. A passing YAML/static check does not establish that external scanners, Vault, cloud identity, Key Vault, or Kubernetes admission controls work in a live environment. Live provider configuration, cluster policy tests, image signing, and end-to-end secret rotation remain deployment tasks.
