variable "db_environment_override" {
  default     = null
  description = "For use in database maintenance contexts or in ephemeral environments only"
  sensitive   = false
  type        = string
}

variable "ephemeral_regression_override" {
  default     = false
  description = "Enables the execution and creation of the regression-wrapper during CodeDeploy deployment. Applies _only_ to ephemeral environments, ignored in established environments"
  sensitive   = false
  nullable    = false
  type        = bool
}

variable "certstores_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the certstores container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "log_router_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the log_router container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "server_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the server container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "adot_collector_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the `adot-collector` image."
  sensitive   = false
  type        = string
}

variable "certstores_image_tag_override" {
  default     = null
  description = "Overrides the `certstores` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "log_router_image_tag_override" {
  default     = null
  description = "Overrides the `log_router` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "server_image_tag_override" {
  default     = null
  description = "Overrides the `server` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "adot_collector_image_tag_override" {
  default     = null
  description = "Overrides the `adot-collector` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
