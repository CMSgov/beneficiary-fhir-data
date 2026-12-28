variable "db_environment_override" {
  default     = null
  description = "For use in database maintenance contexts or in ephemeral environments only"
  sensitive   = false
  type        = string
}

variable "pipeline_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the pipeline container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "ccw_runner_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the ccw-runner container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "pipeline_image_tag_override" {
  default     = null
  description = "Overrides the `ccw-pipeline` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "ccw_runner_image_tag_override" {
  default     = null
  description = "Overrides the `ccw-runner` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
