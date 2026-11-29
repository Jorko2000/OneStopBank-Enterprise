variable "aws_region" { type = string, default = "eu-central-1" }
variable "environment" { type = string, default = "dev" }
variable "cluster_name" { type = string, default = "onestopbank-eks" }
variable "kubernetes_version" { type = string, default = "1.31" }
variable "vpc_cidr" { type = string, default = "10.40.0.0/16" }
variable "private_subnets" {
  type = list(string)
  default = ["10.40.1.0/24", "10.40.2.0/24", "10.40.3.0/24"]
}
variable "public_subnets" {
  type = list(string)
  default = ["10.40.101.0/24", "10.40.102.0/24", "10.40.103.0/24"]
}
variable "node_instance_types" { type = list(string), default = ["t3.large"] }
variable "desired_nodes" { type = number, default = 2 }
variable "min_nodes" { type = number, default = 2 }
variable "max_nodes" { type = number, default = 5 }
