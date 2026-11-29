# AWS EKS foundation

Creates a multi-AZ VPC and EKS managed node group in `eu-central-1` by default.

## Commands
```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform fmt -check
terraform validate
terraform plan
terraform apply
aws eks update-kubeconfig --region eu-central-1 --name onestopbank-eks
```

## Cost and security notes
- This provisions billable AWS resources (EKS control plane, EC2 nodes, NAT gateway, load balancers as deployed). Destroy the environment when not in use.
- Public API endpoint access is enabled for the starter; restrict `cluster_endpoint_public_access_cidrs` before production.
- Dev uses a single NAT gateway; production should evaluate multi-AZ NAT and private egress.
- Use AWS Secrets Manager/External Secrets or Secrets Store CSI for credentials. Do not commit state files, credentials or real tfvars.
- The EKS module and VPC module are pinned. Review upgrades and AWS region service availability before applying.
