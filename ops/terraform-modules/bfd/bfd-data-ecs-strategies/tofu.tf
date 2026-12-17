terraform {
  required_providers {
    external = {
      source = "hashicorp/external"
    }
    http = {
      source = "hashicorp/http"
    }
    aws = {
      source = "hashicorp/aws"
    }
  }
  required_version = "~> 1.12.0"
}
