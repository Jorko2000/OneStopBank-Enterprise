# Argo CD GitOps bootstrap

Install Argo CD into the cluster, replace the repository URL in `onestopbank-apps.yaml`, then apply:

```bash
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
kubectl apply -f platform/gitops/argocd/onestopbank-apps.yaml
```

The application points to the Kustomize base under `platform/kubernetes/base`. Automated sync is enabled, but pruning is intentionally disabled for the starter to reduce accidental deletion risk. Promote reviewed image tags and configuration changes through pull requests.
