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

variable "consume_idr_events_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the consume-idr-events container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "run_idr_pipeline_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the run-idr-pipeline container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "pipeline_image_tag_override" {
  default     = null
  description = "Overrides the `idr-pipeline` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "consume_idr_events_image_tag_override" {
  default     = null
  description = "Overrides the `consume-idr-events` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}

variable "run_idr_pipeline_image_tag_override" {
  default     = null
  description = "Overrides the `run-idr-pipeline` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
