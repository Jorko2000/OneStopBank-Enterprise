# Phase 11 — Cloud-native deployment foundation

## Delivered in this phase

### Kubernetes
- Namespace, runtime ConfigMap and secret template.
- Deployments and ClusterIP Services for ledger and transaction services.
- Readiness/liveness probes using Spring Boot Actuator.
- Resource requests/limits and a same-namespace ingress NetworkPolicy.
- Kustomize base under `platform/kubernetes/base`.

### Helm
- Reusable Spring Boot chart with Deployment, Service and optional HPA.
- Separate values overlays for ledger and transaction services.
- Chart lint is included in CI.

### AWS Terraform
- Pinned AWS provider and VPC/EKS module versions.
- Multi-AZ VPC, private/public subnets, NAT gateway, EKS cluster and managed worker node group.
- Example variables and operational/cost notes.
- Default region: `eu-central-1`.

### CI/CD foundation
- GitHub Actions workflow for Java Maven verification, Go formatting/vet/tests, Python syntax/dependency checks, Angular build, Helm lint and Terraform formatting.
- Container build recipes for Java services, Go risk engine and Python fraud service.

### GitOps
- Argo CD Application manifest pointing at the Kubernetes Kustomize base.
- Automated sync/self-heal enabled; pruning disabled by default.

### Telemetry
- OpenTelemetry Collector config and local Docker Compose service.
- Micrometer OpenTelemetry tracing bridge added to ledger and transaction services.
- Configurable trace sampling; Prometheus metrics remain exposed.

## Important setup notes
- Replace all `REPLACE_OWNER`, `REPLACE_TAG` and repository placeholders.
- The Kubernetes Secret manifest is a template only. Do not apply it with placeholder credentials. Use AWS Secrets Manager with External Secrets or Secrets Store CSI.
- Build and publish container images before deploying. The GitHub Actions workflow currently validates/tests but does not publish images.
- Terraform creates billable resources. Review the plan and AWS costs before applying.
- Restrict the EKS public endpoint to trusted CIDRs before production.
- `platform/kubernetes/base` deploys only the Java ledger and transaction services. PostgreSQL, Redis, Kafka, Keycloak, Go/Python services and frontend ingress need environment-specific managed-service/operator charts and are not automatically provisioned by this base.
- The generic Helm chart is configured for Spring Boot Actuator probes. Do not reuse unchanged for Go or Python services.
- The starter OpenTelemetry Collector uses the debug exporter. Configure a production trace backend (for example Tempo, Jaeger or an OTLP SaaS endpoint) before expecting persistent trace search.
- The NetworkPolicy starter is not a complete least-privilege policy; it allows ingress from the same namespace and needs per-service port/source restrictions.
- Java/Go/Python container builds, Helm rendering, Terraform plan and GitHub Actions were not executed in this environment. Kubernetes multi-document YAML was parsed document-by-document; Helm templates require `helm lint`/`helm template` because they contain Go-template directives. Run the validation steps in CI and a disposable AWS account before production.
