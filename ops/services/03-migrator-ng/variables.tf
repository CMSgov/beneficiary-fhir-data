variable "db_environment_override" {
  default     = null
  description = "For use in database maintenance contexts or in ephemeral environments only"
  sensitive   = false
  type        = string
}

variable "migrator_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the migrator container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "migrator_image_tag_override" {
  default     = null
  description = "Overrides the `migrator-ng` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
