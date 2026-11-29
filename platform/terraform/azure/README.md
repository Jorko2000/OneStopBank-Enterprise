# Azure deployment option

Creates an Azure resource group, VNet/subnet, private AKS cluster networking configuration and a private PostgreSQL Flexible Server. It is an infrastructure baseline, not a complete regulated-bank landing zone. Add private DNS, private endpoints, managed identities/workload identity, Key Vault CSI, Azure Policy, Defender, log analytics, hub-spoke connectivity, WAF/API Management and backup/restore validation before production.

`terraform init && terraform plan -var='postgres_admin=...' -var='postgres_password=...'`. Never commit tfvars or state. Use remote state with locking and secret injection in CI. Costs apply; review the plan and Azure pricing before apply.
