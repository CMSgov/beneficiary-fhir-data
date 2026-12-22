variable "run_locust_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the 'run-locust' container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "run_locust_image_tag_override" {
  default     = null
  description = "Overrides the `run-locust` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
