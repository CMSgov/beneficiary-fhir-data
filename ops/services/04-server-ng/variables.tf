variable "db_environment_override" {
  default     = null
  description = "For use in database maintenance contexts or in ephemeral environments only"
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

variable "datadog_agent_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the datadog_agent container image. If not provided, the default will be used"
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

variable "datadog_agent_image_tag_override" {
  default     = null
  description = "Overrides the `datadog_agent` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "ephemeral_locust_hook_override" {
  default     = false
  description = "Enables the execution and creation of the locust-hook Lambda during ECS deployment. Applies _only_ to ephemeral environments, ignored in established environments"
  sensitive   = false
  nullable    = false
  type        = bool
}

variable "ephemeral_samhsa_hook_override" {
  default     = false
  description = "Enables the execution and creation of the samhsa-hook Lambda during ECS deployment. Applies _only_ to ephemeral environments, ignored in established environments"
  sensitive   = false
  nullable    = false
  type        = bool
}

variable "samhsa_regression_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the 'samhsa-regression' container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "samhsa_regression_image_tag_override" {
  default     = null
  description = "Overrides the `samhsa-regression` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
