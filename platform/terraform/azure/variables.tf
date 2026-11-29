variable "location" { type = string; default = "westeurope" }
variable "prefix" { type = string; default = "onestopbank-demo" }
variable "environment" { type = string; default = "dev" }
variable "postgres_admin" { type = string; sensitive = true }
variable "postgres_password" { type = string; sensitive = true }
