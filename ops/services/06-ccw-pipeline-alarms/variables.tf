variable "manifests_verifier_repository_override" {
  default     = null
  description = "Overrides the ECR repository for the manifests-verifier container image. If not provided, the default will be used"
  sensitive   = false
  type        = string
}

variable "manifests_verifier_image_tag_override" {
  default     = null
  description = "Overrides the `manifests-verifier` image tag. Defaults to the latest BFD version."
  sensitive   = false
  type        = string
}
