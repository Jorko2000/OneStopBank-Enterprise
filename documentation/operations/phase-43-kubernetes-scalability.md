# Phase 43 — Kubernetes scalability and cloud-native deployment

## Delivered
- HPA v2 for ledger and transaction services: CPU 70%, memory 75%, 2–8 replicas.
- Stabilized scale-down and bounded scale-up policies.
- PodDisruptionBudgets with at least one available replica during voluntary disruptions.
- Startup/readiness/liveness probes, graceful termination delay and host-level topology spread.
- Helm chart support for the same capabilities.
- EKS and AKS Kustomize overlays that compose the shared base without exposing a public load balancer.

## Prerequisites
1. Install Metrics Server for CPU/memory HPA metrics.
2. Keep resource requests configured.
3. Use multiple schedulable nodes for replica distribution.
4. Confirm Spring services support SIGTERM and expose the configured Actuator health paths.
5. Configure cloud workload identity and external secret delivery.

## Deploy
```bash
kubectl apply -k platform/kubernetes/overlays/aws-eks
# or
kubectl apply -k platform/kubernetes/overlays/azure-aks
kubectl -n onestopbank get deploy,hpa,pdb,pods
kubectl -n onestopbank describe hpa ledger-service
```

## Rollout and rollback
```bash
kubectl -n onestopbank rollout status deployment/ledger-service
kubectl -n onestopbank rollout history deployment/ledger-service
kubectl -n onestopbank rollout undo deployment/ledger-service
```

## Limitations
- No live cluster validation was performed. HPA requires Metrics Server.
- HPA uses CPU/memory only; Kafka lag autoscaling via KEDA/Prometheus Adapter is not configured.
- PDBs protect voluntary disruptions, not node failures. Host spread uses ScheduleAnyway and does not guarantee zone HA.
- Overlays do not provision clusters, ingress, autoscalers, Metrics Server or External Secrets.
