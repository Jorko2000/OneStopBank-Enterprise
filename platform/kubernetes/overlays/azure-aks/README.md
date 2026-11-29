# AZURE-AKS overlay

Composes the shared Kubernetes base and adds a cloud identity label. It intentionally does not create public ingress or load balancers.

Apply with `kubectl apply -k platform/kubernetes/overlays/azure-aks`.

Prerequisites: Metrics Server for HPA; AWS IRSA/EKS Pod Identity or Azure Workload Identity; External Secrets/Secrets Store CSI; cluster autoscaler/Karpenter (EKS) or Cluster Autoscaler (AKS). Provision infrastructure using the corresponding Terraform root. Review node pools, zones, network policies and private egress before deployment.
