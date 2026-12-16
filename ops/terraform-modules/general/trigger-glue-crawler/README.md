<!-- markdownlint-disable MD013 -->

# `trigger-glue-crawler` General Module

This Module defines a single Lambda function, its Log Group, and corresponding IAM resources for trigger a Glue Crawler based upon its corresponding Table's partition values changing. If a new partition is created, the Lambda will trigger the Crawler.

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
| <a name="provider_archive"></a> [archive](#provider\_archive) | n/a |
| <a name="provider_aws"></a> [aws](#provider\_aws) | n/a |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Inputs

| Name | Description | Type | Default | Required |
| ---- | ----------- | ---- | ------- | :------: |
| <a name="input_crawler_arn"></a> [crawler\_arn](#input\_crawler\_arn) | ARN of the Glue Crawler that the trigger Lambda will invoke | `string` | n/a | yes |
| <a name="input_crawler_name"></a> [crawler\_name](#input\_crawler\_name) | Name of the Glue Crawler that the trigger Lambda will invoke | `string` | n/a | yes |
| <a name="input_database_name"></a> [database\_name](#input\_database\_name) | Name of the Glue Database that will be crawled | `string` | n/a | yes |
| <a name="input_iam_path"></a> [iam\_path](#input\_iam\_path) | The IAM path to apply to all IAM Policies created by this module | `string` | n/a | yes |
| <a name="input_iam_permissions_boundary_arn"></a> [iam\_permissions\_boundary\_arn](#input\_iam\_permissions\_boundary\_arn) | The Permissions Boundary ARN to apply as the Permissions Boundary for all IAM Roles created by this module | `string` | n/a | yes |
| <a name="input_kms_key_arn"></a> [kms\_key\_arn](#input\_kms\_key\_arn) | ARN of the KMS key used to encrypt all resources | `string` | n/a | yes |
| <a name="input_lambda_name"></a> [lambda\_name](#input\_lambda\_name) | The name of the trigger Lambda that will be created by this module | `string` | n/a | yes |
| <a name="input_partitions"></a> [partitions](#input\_partitions) | List of Table partitions. If there are any new partition values for any of these partitions, the trigger Lambda will start the Glue Crawler | `list(string)` | n/a | yes |
| <a name="input_powertools_layer_arn"></a> [powertools\_layer\_arn](#input\_powertools\_layer\_arn) | ARN of the Powertools Lambda layer that the trigger Lambda attaches | `string` | n/a | yes |
| <a name="input_table_name"></a> [table\_name](#input\_table\_name) | Name of the Glue Table that will be crawled | `string` | n/a | yes |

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
| [aws_cloudwatch_log_group.this](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/cloudwatch_log_group) | resource |
| [aws_iam_policy.glue](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_policy) | resource |
| [aws_iam_policy.logs](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_policy) | resource |
| [aws_iam_role.this](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_role) | resource |
| [aws_iam_role_policy_attachment.this](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/iam_role_policy_attachment) | resource |
| [aws_lambda_function.this](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/resources/lambda_function) | resource |
| [archive_file.this](https://registry.terraform.io/providers/hashicorp/archive/latest/docs/data-sources/file) | data source |
| [aws_caller_identity.current](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/caller_identity) | data source |
| [aws_iam_policy_document.glue](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.lambda_assume](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.logs](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/iam_policy_document) | data source |
| [aws_region.current](https://registry.terraform.io/providers/hashicorp/aws/latest/docs/data-sources/region) | data source |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

| Name | Description |
| ---- | ----------- |
| <a name="output_lambda"></a> [lambda](#output\_lambda) | Resource object (aws\_lambda\_function) representing the trigger Lambda created by this module |
<!-- END_TF_DOCS -->
