output "resource_group" { value = azurerm_resource_group.bank.name }
output "aks_name" { value = azurerm_kubernetes_cluster.bank.name }
output "postgres_fqdn" { value = azurerm_postgresql_flexible_server.bank.fqdn }
