<!-- markdownlint-disable MD013 -->

# `alerting` Platform Terraservice

This Terraservice is responsible for defining `platform` or account-wide BFD-controlled alert-related resources (think SNS Topics, Slack Lambda, etc.).

## Direct Terraservice Dependencies

_Note: This does not include transitive dependencies (dependencies of dependencies)._

| Terraservice | Required?
|---|---|---|---|
| `bootstrap` | Yes |
| `config` | Yes |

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
| <a name="provider_archive"></a> [archive](#provider\_archive) | 2.8.1 |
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
| <a name="input_account_type"></a> [account\_type](#input\_account\_type) | The account type being targeted to create platform resources within. Will correspond with<br/>`terraform.workspace`. Necessary on `tofu init` and `tofu workspace select` \_only\_. In all other<br/>situations, the account type will be divined from `terraform.workspace`. | `string` | `null` | no |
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
| <a name="module_log_group_slack_alerter"></a> [log\_group\_slack\_alerter](#module\_log\_group\_slack\_alerter) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_slack_failure"></a> [log\_group\_slack\_failure](#module\_log\_group\_slack\_failure) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_slack_success"></a> [log\_group\_slack\_success](#module\_log\_group\_slack\_success) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_splunk_incident_failure"></a> [log\_group\_splunk\_incident\_failure](#module\_log\_group\_splunk\_incident\_failure) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_splunk_incident_success"></a> [log\_group\_splunk\_incident\_success](#module\_log\_group\_splunk\_incident\_success) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_terraservice"></a> [terraservice](#module\_terraservice) | ../../terraform-modules/bfd/bfd-platform-service | n/a |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Resources

| Name | Type |
| ---- | ---- |
| [aws_cloudwatch_event_rule.guardduty_runtime_health](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/cloudwatch_event_rule) | resource |
| [aws_cloudwatch_event_target.guardduty_runtime_health](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/cloudwatch_event_target) | resource |
| [aws_iam_policy.slack_alerter_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.slack_alerter_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.slack_alerter_sqs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.slack_topic_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.splunk_topic_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_role.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.slack_topic](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.splunk_topic](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role_policy_attachment.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.slack_topic](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.splunk_topic](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_lambda_event_source_mapping.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_event_source_mapping) | resource |
| [aws_lambda_function.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function) | resource |
| [aws_lambda_function_event_invoke_config.slack_aleter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function_event_invoke_config) | resource |
| [aws_lambda_permission.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_permission) | resource |
| [aws_sns_topic.slack](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic) | resource |
| [aws_sns_topic.splunk_incident](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic) | resource |
| [aws_sns_topic_policy.slack](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic_policy) | resource |
| [aws_sns_topic_policy.splunk_incident](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic_policy) | resource |
| [aws_sns_topic_subscription.slack_alerter_slack_queues](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic_subscription) | resource |
| [aws_sns_topic_subscription.slack_alerter_splunk_queue](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic_subscription) | resource |
| [aws_sns_topic_subscription.splunk_incident](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sns_topic_subscription) | resource |
| [aws_sqs_queue.slack_alerter_dlq](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sqs_queue) | resource |
| [aws_sqs_queue.slack_alerter_invoke](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sqs_queue) | resource |
| [aws_sqs_queue_policy.slack_alerter_invoke](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sqs_queue_policy) | resource |
| [aws_sqs_queue_redrive_allow_policy.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sqs_queue_redrive_allow_policy) | resource |
| [aws_sqs_queue_redrive_policy.slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/sqs_queue_redrive_policy) | resource |
| [archive_file.slack_alerter_src](https://registry.terraform.io/providers/hashicorp/archive/2.8.1/docs/data-sources/file) | data source |
| [aws_iam_policy_document.lambda_assume_slack_alerter](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.service_assume_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.slack_alerter_invoke](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.slack_alerter_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.slack_alerter_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.slack_alerter_sqs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.slack_topic_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.splunk_topic_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.topic_template](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_lambda_layer_version.powertools](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/lambda_layer_version) | data source |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

No outputs.
<!-- END_TF_DOCS -->
