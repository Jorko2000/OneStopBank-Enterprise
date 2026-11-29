variable "aws_region" {
  description = "AWS region for the selected environment"
  type        = string
  default     = "eu-central-1"
}

provider "aws" {
  region = var.aws_region
}
