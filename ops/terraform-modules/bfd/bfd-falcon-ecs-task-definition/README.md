<!-- markdownlint-disable MD013 -->

# `bfd-falcon-ecs-task-definition` BFD Module

This module creates an ECS Task Definition for BFD Fargate Tasks with the CrowdStrike Falcon Container sensor attached to every container. It also creates a Falcon-specific IAM Policy and attaches it to the Execution Role provided by the caller.

Falcon wiring follows the output of CMS's required CrowdStrike ECS Fargate patching utility, extended so that every container is wrapped with the Falcon sensor. Each container gets its own private Falcon volume, the shared sensor volume mounted read-only, a per-container `tmp-<name>` volume mounted at `/tmp`, and `SYS_PTRACE`, and each depends on the Falcon init container completing first. The Falcon CID and provisioning token come from a single pair of platform SSM Parameters and are injected into every wrapped container, with the same `FALCONCTL_OPT_TAGS` value for all containers in the Task.

This module is designed specifically for BFD Terraservices and expects the platform-level `crowdstrike_falcon` SSM Parameters and the `bfd-platform-crowdstrike-falcon` ECR Repository to exist. Wrapped container images that run as a non-root user must declare `VOLUME ["/tmp"]` with `/tmp` writable by that user, because the module mounts a per-container `tmp-<name>` volume there and ECS initializes a mounted volume from the image directory only when it is declared. Containers that run as root can write to the fresh volume regardless. The caller owns the Execution Role, Task Role, CloudWatch Log Groups, ECS Cluster, and ECS Service. The module reads each wrapped container image's entrypoint and command from ECR at plan time. The Task Definition always uses arm64 Fargate.

<!-- BEGIN_TF_DOCS -->
<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Requirements

| Name | Version |
| ---- | ------- |
| <a name="requirement_terraform"></a> [terraform](#requirement\_terraform) | ~> 1.12.0 |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Providers

| Name | Version |
| ---- | ------- |
| <a name="provider_aws"></a> [aws](#provider\_aws) | n/a |
| <a name="provider_external"></a> [external](#provider\_external) | n/a |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Inputs

| Name | Description | Type | Default | Required |
| ---- | ----------- | ---- | ------- | :------: |
| <a name="input_bfd_env"></a> [bfd\_env](#input\_bfd\_env) | BFD environment name used in Falcon sensor tags. | `string` | n/a | yes |
| <a name="input_cluster_name"></a> [cluster\_name](#input\_cluster\_name) | ECS Cluster name used in Falcon sensor tags. | `string` | n/a | yes |
| <a name="input_container_image_repository_name"></a> [container\_image\_repository\_name](#input\_container\_image\_repository\_name) | Name of the ECR Repository containing the main container image. | `string` | n/a | yes |
| <a name="input_container_image_tag"></a> [container\_image\_tag](#input\_container\_image\_tag) | Image tag of the main container image. | `string` | n/a | yes |
| <a name="input_container_name"></a> [container\_name](#input\_container\_name) | Name of the main container. | `string` | n/a | yes |
| <a name="input_execution_role_arn"></a> [execution\_role\_arn](#input\_execution\_role\_arn) | ARN of the Execution Role that receives the Falcon Policy. | `string` | n/a | yes |
| <a name="input_iam_path"></a> [iam\_path](#input\_iam\_path) | IAM path for the Falcon Policy. | `string` | n/a | yes |
| <a name="input_log_configuration"></a> [log\_configuration](#input\_log\_configuration) | Log configuration for the main container. | <pre>object({<br/>    driver        = optional(string, "awslogs")<br/>    log_group     = optional(string)<br/>    stream_prefix = optional(string)<br/>    buffer = optional(object({<br/>      max_buffer_size = optional(string, "25m")<br/>      mode            = optional(string, "non-blocking")<br/>    }))<br/>  })</pre> | n/a | yes |
| <a name="input_platform_kms_key_arn"></a> [platform\_kms\_key\_arn](#input\_platform\_kms\_key\_arn) | ARN of the platform KMS Key that encrypts the Falcon SSM Parameters. | `string` | n/a | yes |
| <a name="input_task_cpu"></a> [task\_cpu](#input\_task\_cpu) | CPU units allocated to the Task. | `number` | n/a | yes |
| <a name="input_task_family"></a> [task\_family](#input\_task\_family) | Family name for the ECS Task Definition. | `string` | n/a | yes |
| <a name="input_task_memory"></a> [task\_memory](#input\_task\_memory) | Memory in MiB allocated to the Task. | `number` | n/a | yes |
| <a name="input_task_role_arn"></a> [task\_role\_arn](#input\_task\_role\_arn) | ARN of the Task Role assumed by the containers at runtime. | `string` | n/a | yes |
| <a name="input_container_depends_on"></a> [container\_depends\_on](#input\_container\_depends\_on) | Containers that must meet the given condition before the main container starts. | <pre>list(object({<br/>    containerName = string<br/>    condition     = string<br/>  }))</pre> | `[]` | no |
| <a name="input_container_resources"></a> [container\_resources](#input\_container\_resources) | Container-level CPU and memory settings for the main container. | <pre>object({<br/>    cpu               = optional(number)<br/>    memory            = optional(number)<br/>    memoryReservation = optional(number)<br/>  })</pre> | <pre>{<br/>  "cpu": 0<br/>}</pre> | no |
| <a name="input_environment"></a> [environment](#input\_environment) | Environment variables for the main container. The module adds `FALCONCTL_OPT_TAGS`. | <pre>list(object({<br/>    name  = string<br/>    value = string<br/>  }))</pre> | `[]` | no |
| <a name="input_ephemeral_storage_size_gib"></a> [ephemeral\_storage\_size\_gib](#input\_ephemeral\_storage\_size\_gib) | Ephemeral storage size in GiB. `null` uses the Fargate default. | `number` | `null` | no |
| <a name="input_falcon_image_tag"></a> [falcon\_image\_tag](#input\_falcon\_image\_tag) | Image tag of the Falcon Container sensor in the platform ECR Repository. | `string` | `"8.13.0-8303"` | no |
| <a name="input_health_check"></a> [health\_check](#input\_health\_check) | Docker health check for the main container. | <pre>object({<br/>    command     = list(string)<br/>    interval    = optional(number)<br/>    timeout     = optional(number)<br/>    retries     = optional(number)<br/>    startPeriod = optional(number)<br/>  })</pre> | `null` | no |
| <a name="input_mount_points"></a> [mount\_points](#input\_mount\_points) | Additional volume mounts for the main container. The module always mounts<br/>a per-container `tmp-<name>` volume at `/tmp` and adds the Falcon volumes. | <pre>list(object({<br/>    sourceVolume  = string<br/>    containerPath = string<br/>    readOnly      = optional(bool, false)<br/>  }))</pre> | `[]` | no |
| <a name="input_pid_mode"></a> [pid\_mode](#input\_pid\_mode) | Process namespace mode for the Task containers. | `string` | `null` | no |
| <a name="input_port_mappings"></a> [port\_mappings](#input\_port\_mappings) | Port mappings for the main container. | <pre>list(object({<br/>    containerPort = number<br/>    hostPort      = optional(number)<br/>    name          = optional(string)<br/>    protocol      = optional(string, "tcp")<br/>  }))</pre> | `[]` | no |
| <a name="input_secrets"></a> [secrets](#input\_secrets) | Secrets for the main container. The module adds `FALCONCTL_OPT_CID` and<br/>`FALCONCTL_OPT_PROVISIONING_TOKEN`. | <pre>list(object({<br/>    name      = string<br/>    valueFrom = string<br/>  }))</pre> | `[]` | no |
| <a name="input_sidecars"></a> [sidecars](#input\_sidecars) | Sidecar containers to run alongside the main container. | <pre>list(object({<br/>    name                   = string<br/>    image_repository_name  = string<br/>    image_tag              = string<br/>    essential              = optional(bool, false)<br/>    command                = optional(list(string), [])<br/>    cpu                    = optional(number)<br/>    memory                 = optional(number)<br/>    memoryReservation      = optional(number)<br/>    user                   = optional(string)<br/>    readonlyRootFilesystem = optional(bool, true)<br/><br/>    environment = optional(list(object({<br/>      name  = string<br/>      value = string<br/>    })), [])<br/><br/>    secrets = optional(list(object({<br/>      name      = string<br/>      valueFrom = string<br/>    })), [])<br/><br/>    mountPoints = optional(list(object({<br/>      sourceVolume  = string<br/>      containerPath = string<br/>      readOnly      = optional(bool, false)<br/>    })), [])<br/><br/>    tmpfs = optional(list(object({<br/>      containerPath = string<br/>      size          = optional(number)<br/>      mountOptions  = optional(list(string), ["uid=1001", "gid=1001"])<br/>    })), [])<br/><br/>    dependsOn = optional(list(object({<br/>      containerName = string<br/>      condition     = string<br/>    })), [])<br/><br/>    healthCheck = optional(object({<br/>      command     = list(string)<br/>      interval    = optional(number)<br/>      timeout     = optional(number)<br/>      retries     = optional(number)<br/>      startPeriod = optional(number)<br/>    }))<br/><br/>    firelensConfiguration = optional(object({<br/>      type    = optional(string, "fluentbit")<br/>      options = optional(map(string), {})<br/>    }))<br/><br/>    logConfiguration = optional(object({<br/>      driver        = optional(string, "awslogs")<br/>      log_group     = optional(string)<br/>      stream_prefix = optional(string)<br/>      buffer = optional(object({<br/>        max_buffer_size = optional(string, "25m")<br/>        mode            = optional(string, "non-blocking")<br/>      }))<br/>    }))<br/>  }))</pre> | `[]` | no |
| <a name="input_stop_timeout"></a> [stop\_timeout](#input\_stop\_timeout) | Seconds to wait before stopping the main container. | `number` | `null` | no |
| <a name="input_tags"></a> [tags](#input\_tags) | Additional tags for the Task Definition. The module adds `*.image_tag`<br/>tags for each wrapped container and a `falcon.image_tag` tag. | `map(string)` | `{}` | no |
| <a name="input_tmpfs"></a> [tmpfs](#input\_tmpfs) | Temporary file systems for the main container. `size` is in MiB. | <pre>list(object({<br/>    containerPath = string<br/>    size          = optional(number)<br/>  }))</pre> | `[]` | no |
| <a name="input_volumes"></a> [volumes](#input\_volumes) | Additional empty volume names to declare on the Task. The module always<br/>declares a per-container `tmp-<name>` volume mounted at `/tmp` for each<br/>wrapped container. | `list(string)` | `[]` | no |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Modules

No modules.

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Resources

| Name | Type |
| ---- | ---- |
| [aws_ecs_task_definition.task](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/ecs_task_definition) | resource |
| [aws_iam_policy.falcon](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_policy) | resource |
| [aws_iam_role_policy_attachment.falcon](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_role_policy_attachment) | resource |
| [aws_ecr_image.app](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_image) | data source |
| [aws_ecr_image.falcon](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_image) | data source |
| [aws_ecr_image.sidecar](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_image) | data source |
| [aws_ecr_repository.app](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_repository) | data source |
| [aws_ecr_repository.falcon](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_repository) | data source |
| [aws_ecr_repository.sidecar](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ecr_repository) | data source |
| [aws_iam_policy_document.falcon](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/iam_policy_document) | data source |
| [aws_region.current](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/region) | data source |
| [aws_ssm_parameter.falcon_cid](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ssm_parameter) | data source |
| [aws_ssm_parameter.falcon_provisioning_token](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/ssm_parameter) | data source |
| [external_external.app_image_config](https://registry.terraform.io/providers/hashicorp/external/latest/docs/data-sources/external) | data source |
| [external_external.sidecar_image_config](https://registry.terraform.io/providers/hashicorp/external/latest/docs/data-sources/external) | data source |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

| Name | Description |
| ---- | ----------- |
| <a name="output_task_definition_arn"></a> [task\_definition\_arn](#output\_task\_definition\_arn) | ARN of the ECS Task Definition. |
| <a name="output_task_definition_family"></a> [task\_definition\_family](#output\_task\_definition\_family) | Family name of the ECS Task Definition. |
| <a name="output_task_definition_revision"></a> [task\_definition\_revision](#output\_task\_definition\_revision) | Revision number of the ECS Task Definition. |
<!-- END_TF_DOCS -->
