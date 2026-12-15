<!-- markdownlint-disable MD013 -->

# `idr-bfd-validator` Terraservice

## Direct Terraservice Dependencies

_Note: This does not include transitive dependencies (dependencies of dependencies)._

| Terraservice | Required for Established? | Required for Ephemeral? | Details |
| --- | --- | --- | --- |
| `config` | Yes | Yes | N/A |
| `cluster` | Yes | Yes | N/A |
| `database` | Yes | No | This Terraservice may be skipped in **ephemeral environments** by specifying the `db_environment_override` in ephemeral environments to an existing cluster in the same seed environment |
| `migrator` | Yes | No | This Terraservice may be skipped in **ephemeral environments**, if is known that there are no new migrations to run |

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
| <a name="provider_aws"></a> [aws](#provider\_aws) | 6.75.0 |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Inputs

| Name | Description | Type | Default | Required |
| ---- | ----------- | ---- | ------- | :------: |
| <a name="input_container_repository_override"></a> [container\_repository\_override](#input\_container\_repository\_override) | Overrides the ECR repository for the validator container image. If not provided, the default will be used | `string` | `null` | no |
| <a name="input_container_version_override"></a> [container\_version\_override](#input\_container\_version\_override) | Overrides the version for validator container image resolution. If not provided, the latest BFD version will be used | `string` | `null` | no |
| <a name="input_db_environment_override"></a> [db\_environment\_override](#input\_db\_environment\_override) | For use in database maintenance contexts or in ephemeral environments only | `string` | `null` | no |
| <a name="input_parent_env"></a> [parent\_env](#input\_parent\_env) | The parent environment of the current solution. Will correspond with `terraform.workspace`".<br/>Necessary on `tofu init` and `tofu workspace select` \_only\_. In all other situations, parent env<br/>will be divined from `terraform.workspace`. | `string` | `null` | no |
| <a name="input_region"></a> [region](#input\_region) | n/a | `string` | `"us-east-1"` | no |
| <a name="input_secondary_region"></a> [secondary\_region](#input\_secondary\_region) | n/a | `string` | `"us-west-2"` | no |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Modules

| Name | Source | Version |
| ---- | ------ | ------- |
| <a name="module_terraservice"></a> [terraservice](#module\_terraservice) | ../../terraform-modules/bfd/bfd-terraservice | n/a |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Resources

| Name | Type |
| ---- | ---- |
| [aws_cloudwatch_log_group.messages](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/cloudwatch_log_group) | resource |
| [aws_ecs_task_definition.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/ecs_task_definition) | resource |
| [aws_iam_policy.execution_ecr](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.execution_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.execution_ssm_params](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.rds](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.schedule_ecs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.schedule_iam](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.sns](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_role.execution](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.schedule](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.task](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role_policy_attachment.execution](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.schedule](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.task](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_scheduler_schedule.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/scheduler_schedule) | resource |
| [aws_scheduler_schedule_group.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/scheduler_schedule_group) | resource |
| [aws_security_group.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/security_group) | resource |
| [aws_vpc_security_group_egress_rule.allow_all_traffic_ipv4](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_egress_rule) | resource |
| [aws_vpc_security_group_ingress_rule.allow_db_access](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_ingress_rule) | resource |
| [aws_ecr_image.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_image) | data source |
| [aws_ecr_repository.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_repository) | data source |
| [aws_ecs_cluster.main](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecs_cluster) | data source |
| [aws_iam_policy_document.execution_ecr](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.execution_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.execution_ssm_params](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.rds](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.schedule_ecs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.schedule_iam](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.service_assume_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.sns](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_rds_cluster.main](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/rds_cluster) | data source |
| [aws_security_group.aurora_cluster](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/security_group) | data source |
| [aws_sns_topic.slack](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/sns_topic) | data source |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

No outputs.
<!-- END_TF_DOCS -->
