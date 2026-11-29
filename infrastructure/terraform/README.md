# Terraform infrastructure

Terraform provisions AWS infrastructure using reusable modules. Recommended modules:
VPC, private/public subnets, security groups, EKS, RDS, ElastiCache, S3, ECR, IAM,
KMS, Secrets Manager, load balancer and monitoring.

Before applying:
1. Configure a remote encrypted state backend and locking.
2. Pin provider and module versions.
3. Review `terraform plan`.
4. Use separate AWS accounts or isolated environments for dev/staging/prod.
5. Never commit state files, credentials or real `.tfvars`.
6. Use least-privilege deployment roles and approval gates for production.

The initial repository intentionally does not create billable cloud resources.
