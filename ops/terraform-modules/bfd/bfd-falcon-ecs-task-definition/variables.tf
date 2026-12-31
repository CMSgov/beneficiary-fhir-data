variable "bfd_env" {
  description = "BFD environment name used in Falcon sensor tags."
  type        = string
}

variable "platform_kms_key_arn" {
  description = "ARN of the platform KMS Key that encrypts the Falcon SSM Parameters."
  type        = string
}

variable "cluster_name" {
  description = "ECS Cluster name used in Falcon sensor tags."
  type        = string
}

variable "iam_path" {
  description = "IAM path for the Falcon Policy."
  type        = string
}

variable "execution_role_arn" {
  description = "ARN of the Execution Role that receives the Falcon Policy."
  type        = string
}

variable "task_role_arn" {
  description = "ARN of the Task Role assumed by the containers at runtime."
  type        = string
}

variable "tags" {
  default     = {}
  description = <<-EOF
    Additional tags for the Task Definition. The module adds `*.image_tag`
    tags for each wrapped container and a `falcon.image_tag` tag.
  EOF
  type        = map(string)
}

variable "task_family" {
  description = "Family name for the ECS Task Definition."
  type        = string
}

variable "task_cpu" {
  description = "CPU units allocated to the Task."
  type        = number
}

variable "task_memory" {
  description = "Memory in MiB allocated to the Task."
  type        = number
}

variable "pid_mode" {
  default     = null
  description = "Process namespace mode for the Task containers."
  type        = string
}

variable "ephemeral_storage_size_gib" {
  default     = null
  description = "Ephemeral storage size in GiB. `null` uses the Fargate default."
  type        = number
}

variable "volumes" {
  default     = []
  description = <<-EOF
    Additional empty volume names to declare on the Task. The module always
    declares a per-container `tmp-<name>` volume mounted at `/tmp` for each
    wrapped container.
  EOF
  type        = list(string)
}

variable "container_name" {
  description = "Name of the main container."
  type        = string
}

variable "container_image_repository_name" {
  description = "Name of the ECR Repository containing the main container image."
  type        = string
}

variable "container_image_tag" {
  description = "Image tag of the main container image."
  type        = string
}

variable "environment" {
  default     = []
  description = <<-EOF
  Environment variables for the main container. The module adds `FALCONCTL_OPT_TAGS`.
  EOF
  type = list(object({
    name  = string
    value = string
  }))
}

variable "secrets" {
  default     = []
  description = <<-EOF
  Secrets for the main container. The module adds `FALCONCTL_OPT_CID` and
  `FALCONCTL_OPT_PROVISIONING_TOKEN`.
  EOF
  type = list(object({
    name      = string
    valueFrom = string
  }))
}

variable "port_mappings" {
  default     = []
  description = "Port mappings for the main container."
  type = list(object({
    containerPort = number
    hostPort      = optional(number)
    name          = optional(string)
    protocol      = optional(string, "tcp")
  }))
}

variable "mount_points" {
  default     = []
  description = <<-EOF
    Additional volume mounts for the main container. The module always mounts
    a per-container `tmp-<name>` volume at `/tmp` and adds the Falcon volumes.
  EOF
  type = list(object({
    sourceVolume  = string
    containerPath = string
    readOnly      = optional(bool, false)
  }))
}

variable "container_depends_on" {
  default     = []
  description = "Containers that must meet the given condition before the main container starts."
  type = list(object({
    containerName = string
    condition     = string
  }))
}

variable "tmpfs" {
  default     = []
  description = "Temporary file systems for the main container. `size` is in MiB."
  type = list(object({
    containerPath = string
    size          = optional(number)
    mountOptions  = optional(list(string), ["uid=1001", "gid=1001"])
  }))
}

variable "health_check" {
  default     = null
  description = "Docker health check for the main container."
  type = object({
    command     = list(string)
    interval    = optional(number)
    timeout     = optional(number)
    retries     = optional(number)
    startPeriod = optional(number)
  })
}

variable "container_resources" {
  default     = { cpu = 0 }
  description = "Container-level CPU and memory settings for the main container."
  type = object({
    cpu                = optional(number)
    memory             = optional(number)
    memory_reservation = optional(number)
  })
}

variable "stop_timeout" {
  default     = null
  description = "Seconds to wait before stopping the main container."
  type        = number
}

variable "log_configuration" {
  description = "Log configuration for the main container."
  type = object({
    driver        = optional(string, "awslogs")
    log_group     = optional(string)
    stream_prefix = optional(string)
    buffer = optional(object({
      max_buffer_size = optional(string, "25m")
      mode            = optional(string, "non-blocking")
    }))
  })
}

variable "falcon_image_tag" {
  default     = "8.13.0-8303"
  description = "Image tag of the Falcon Container sensor in the platform ECR Repository."
  type        = string
}

variable "sidecars" {
  default     = []
  description = "Sidecar containers to run alongside the main container."
  type = list(object({
    name                     = string
    image_repository_name    = string
    image_tag                = string
    essential                = optional(bool, false)
    command                  = optional(list(string), [])
    cpu                      = optional(number)
    memory                   = optional(number)
    memory_reservation       = optional(number)
    user                     = optional(string)
    readonly_root_filesystem = optional(bool, true)

    environment = optional(list(object({
      name  = string
      value = string
    })), [])

    secrets = optional(list(object({
      name      = string
      valueFrom = string
    })), [])

    mount_points = optional(list(object({
      sourceVolume  = string
      containerPath = string
      readOnly      = optional(bool, false)
    })), [])

    tmpfs = optional(list(object({
      containerPath = string
      size          = optional(number)
      mountOptions  = optional(list(string), ["uid=1001", "gid=1001"])
    })), [])

    depends_on = optional(list(object({
      containerName = string
      condition     = string
    })), [])

    health_check = optional(object({
      command     = list(string)
      interval    = optional(number)
      timeout     = optional(number)
      retries     = optional(number)
      startPeriod = optional(number)
    }))

    firelens_configuration = optional(object({
      type    = optional(string, "fluentbit")
      options = optional(map(string), {})
    }))

    log_configuration = optional(object({
      driver        = optional(string, "awslogs")
      log_group     = optional(string)
      stream_prefix = optional(string)
      buffer = optional(object({
        max_buffer_size = optional(string, "25m")
        mode            = optional(string, "non-blocking")
      }))
    }))
  }))
}
