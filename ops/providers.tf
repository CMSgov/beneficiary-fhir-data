# Shared provider versions for every Terraservice. Each `~> X.Y.0` constraint pins the
# major and minor versions and allows patch updates.
terraform {
  required_providers {
    archive = {
      source  = "hashicorp/archive"
      version = "~> 2.8.0"
    }
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75.0"
    }
    external = {
      source  = "hashicorp/external"
      version = "~> 2.4.0"
    }
    http = {
      source  = "hashicorp/http"
      version = "~> 3.6.0"
    }
    null = {
      source  = "hashicorp/null"
      version = "~> 3.3.0"
    }
  }
}
