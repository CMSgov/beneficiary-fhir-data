<!-- markdownlint-disable MD013 -->

# `high-retention-log-group` General Module

This Terraform Module defines a log group that requires a minimum retention of 7 years.

This module exports the full properties of the created `log_group` resource for any log group.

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

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Inputs

| Name | Description | Type | Default | Required |
| ---- | ----------- | ---- | ------- | :------: |
| <a name="input_name"></a> [name](#input\_name) | n/a | `string` | n/a | yes |
| <a name="input_kms_key_id"></a> [kms\_key\_id](#input\_kms\_key\_id) | Optional KMS key ARN for encrypting the log group. | `string` | `null` | no |
| <a name="input_log_retention_days"></a> [log\_retention\_days](#input\_log\_retention\_days) | n/a | `number` | `2557` | no |
| <a name="input_skip_destroy"></a> [skip\_destroy](#input\_skip\_destroy) | Set true to skip destroying the log group. | `bool` | `true` | no |
| <a name="input_tags"></a> [tags](#input\_tags) | Tags to apply to the CloudWatch log group. | `map(string)` | `{}` | no |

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

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

| Name | Description |
| ---- | ----------- |
| <a name="output_arn"></a> [arn](#output\_arn) | ARN of the CloudWatch log group created by this module. |
| <a name="output_log_group"></a> [log\_group](#output\_log\_group) | `aws_cloudwatch_log_group` resource created by this module. |
| <a name="output_name"></a> [name](#output\_name) | Name of the CloudWatch log group created by this module. |
<!-- END_TF_DOCS -->
