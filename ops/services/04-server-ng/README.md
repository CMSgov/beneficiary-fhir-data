<!-- markdownlint-disable MD013 -->

# `server-ng` Service

This subfolder contains the Terraform configuration (Task Definitions, ECS Service definitions, etc.) for the "next-gen" BFD Server V3 ECS Service and all related infrastructure.

## Direct Terraservice Dependencies

_Note: This does not include transitive dependencies (dependencies of dependencies)._

| Terraservice | Required for Established? | Required for Ephemeral? | Details |
|---|---|---|---|
| `base` | Yes | Yes | N/A |
| `config` | Yes | Yes | N/A |
| `cluster` | Yes | Yes | N/A |
| `database` | Yes | No | This Terraservice may be skipped in **ephemeral environments** by specifying the `db_environment_override` in ephemeral environments to an existing cluster in the same seed environment |
| `migrator` | Yes | No | This Terraservice may be skipped in **ephemeral environments**, if is known that there are no new migrations to run |

## `samhsa-regression` Lambda

This service defines the resources for a Lambda, `bfd-${env}-server-ng-samhsa-regression`, which runs the SAMHSA filtering regression suite (from `apps/utils/samhsa-regression-tests`) against the V3 BFD Server. The Lambda is invoked synchronously by the `samhsa-hook` wrapper Lambda during an ECS service deployment, but can also be invoked directly by an operator or automation. Like the hook itself, the Lambda is only created in established environments, or in ephemeral environments where `ephemeral_samhsa_hook_override` is set.

The `samhsa-regression` Lambda can be [invoked synchronously](https://docs.aws.amazon.com/lambda/latest/dg/invocation-sync.html) using the `InvokeFunction` AWS API Action (e.g. `aws lambda invoke...`) with the following `payload` schema:

```json
{
  "host": "<v3 server host to test, e.g. https://<load-balancer-ip>:<port>",
  "tablesample": <percentage of database rows to sample; optional, defaults to 10.0>,
  "limit": <maximum number of requests per test case; optional, defaults to 300>,
  "concurrency": <number of concurrent requests; optional, defaults to 10>
}
```

The Lambda will return the following `payload` response schema:

```json
{
  "result": "<success|failed; overall result of the regression suite>",
  "message": "SAMHSA regression tests finished. See 'log_stream_name' and 'log_group_name' properties for CloudWatch Log output location",
  "log_stream_name": "<log stream name>",
  "log_group_name": "<log group name>"
}
```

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
| <a name="provider_external"></a> [external](#provider\_external) | 2.4.2 |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Inputs

| Name | Description | Type | Default | Required |
| ---- | ----------- | ---- | ------- | :------: |
| <a name="input_datadog_agent_repository_override"></a> [datadog\_agent\_repository\_override](#input\_datadog\_agent\_repository\_override) | Overrides the ECR repository for the datadog\_agent container image. If not provided, the default will be used | `string` | `null` | no |
| <a name="input_datadog_agent_version_override"></a> [datadog\_agent\_version\_override](#input\_datadog\_agent\_version\_override) | Overrides the version for datadog\_agent container image resolution. If not provided, the latest BFD version will be used | `string` | `null` | no |
| <a name="input_db_environment_override"></a> [db\_environment\_override](#input\_db\_environment\_override) | For use in database maintenance contexts or in ephemeral environments only | `string` | `null` | no |
| <a name="input_ephemeral_locust_hook_override"></a> [ephemeral\_locust\_hook\_override](#input\_ephemeral\_locust\_hook\_override) | Enables the execution and creation of the locust-hook Lambda during ECS deployment. Applies _only_ to ephemeral environments, ignored in established environments | `bool` | `false` | no |
| <a name="input_ephemeral_samhsa_hook_override"></a> [ephemeral\_samhsa\_hook\_override](#input\_ephemeral\_samhsa\_hook\_override) | Enables the execution and creation of the samhsa-hook Lambda during ECS deployment. Applies _only_ to ephemeral environments, ignored in established environments | `bool` | `false` | no |
| <a name="input_log_router_repository_override"></a> [log\_router\_repository\_override](#input\_log\_router\_repository\_override) | Overrides the ECR repository for the log\_router container image. If not provided, the default will be used | `string` | `null` | no |
| <a name="input_log_router_version_override"></a> [log\_router\_version\_override](#input\_log\_router\_version\_override) | Overrides the version for log\_router container image resolution. If not provided, the latest BFD version will be used | `string` | `null` | no |
| <a name="input_parent_env"></a> [parent\_env](#input\_parent\_env) | The parent environment of the current solution. Will correspond with `terraform.workspace`".<br/>Necessary on `tofu init` and `tofu workspace select` \_only\_. In all other situations, parent env<br/>will be divined from `terraform.workspace`. | `string` | `null` | no |
| <a name="input_region"></a> [region](#input\_region) | n/a | `string` | `"us-east-1"` | no |
| <a name="input_samhsa_regression_repository_override"></a> [samhsa\_regression\_repository\_override](#input\_samhsa\_regression\_repository\_override) | Overrides the ECR repository for the 'samhsa-regression' container image. If not provided, the default will be used | `string` | `null` | no |
| <a name="input_samhsa_regression_version_override"></a> [samhsa\_regression\_version\_override](#input\_samhsa\_regression\_version\_override) | Overrides the version for 'samhsa-regression' container image resolution. If not provided, the latest BFD version will be used | `string` | `null` | no |
| <a name="input_secondary_region"></a> [secondary\_region](#input\_secondary\_region) | n/a | `string` | `"us-west-2"` | no |
| <a name="input_server_repository_override"></a> [server\_repository\_override](#input\_server\_repository\_override) | Overrides the ECR repository for the server container image. If not provided, the default will be used | `string` | `null` | no |
| <a name="input_server_version_override"></a> [server\_version\_override](#input\_server\_version\_override) | Overrides the version for server container image resolution. If not provided, the latest BFD version will be used | `string` | `null` | no |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Modules

| Name | Source | Version |
| ---- | ------ | ------- |
| <a name="module_bucket_s3logs"></a> [bucket\_s3logs](#module\_bucket\_s3logs) | ../../terraform-modules/general/secure-bucket | n/a |
| <a name="module_data_strategies"></a> [data\_strategies](#module\_data\_strategies) | ../../terraform-modules/bfd/bfd-data-ecs-strategies | n/a |
| <a name="module_log_group_datadog_agent_messages"></a> [log\_group\_datadog\_agent\_messages](#module\_log\_group\_datadog\_agent\_messages) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_locust_hook"></a> [log\_group\_locust\_hook](#module\_log\_group\_locust\_hook) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_log_router_messages"></a> [log\_group\_log\_router\_messages](#module\_log\_group\_log\_router\_messages) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_s3logs"></a> [log\_group\_s3logs](#module\_log\_group\_s3logs) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_samhsa_hook"></a> [log\_group\_samhsa\_hook](#module\_log\_group\_samhsa\_hook) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_samhsa_regression"></a> [log\_group\_samhsa\_regression](#module\_log\_group\_samhsa\_regression) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_server_healthchecks"></a> [log\_group\_server\_healthchecks](#module\_log\_group\_server\_healthchecks) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_server_messages"></a> [log\_group\_server\_messages](#module\_log\_group\_server\_messages) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_server_nonjson"></a> [log\_group\_server\_nonjson](#module\_log\_group\_server\_nonjson) | ../../terraform-modules/general/high-retention-log-group | n/a |
| <a name="module_log_group_service_connect_messages"></a> [log\_group\_service\_connect\_messages](#module\_log\_group\_service\_connect\_messages) | ../../terraform-modules/general/high-retention-log-group | n/a |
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
| [aws_acm_certificate.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/acm_certificate) | resource |
| [aws_appautoscaling_policy.server_track_cpu](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/appautoscaling_policy) | resource |
| [aws_appautoscaling_target.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/appautoscaling_target) | resource |
| [aws_cloudwatch_log_subscription_filter.s3logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/cloudwatch_log_subscription_filter) | resource |
| [aws_dynamodb_table.patient_match_audit_table](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/dynamodb_table) | resource |
| [aws_ecs_service.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/ecs_service) | resource |
| [aws_ecs_task_definition.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/ecs_task_definition) | resource |
| [aws_iam_policy.deploy_ecs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.deploy_elbv2](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.deploy_iam](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.dynamodb](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.execution_ecr](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.execution_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.execution_secrets](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.locust_hook_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.locust_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.locust_hook_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.rds](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.run_locust_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.run_samhsa_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.s3logs_cw_firehose](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.s3logs_firehose_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.s3logs_firehose_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.s3logs_firehose_s3](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_hook_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_hook_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_regression_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_regression_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.samhsa_regression_ssm](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.server_metrics](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.service_connect_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.service_connect_pca](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.service_connect_secrets_manager](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_policy.ssm_params](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_policy) | resource |
| [aws_iam_role.deploy](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.execution_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.run_locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.run_samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.s3logs_cw](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.s3logs_firehose](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.samhsa_regression_scheduler](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.service_connect](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role.service_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role) | resource |
| [aws_iam_role_policy_attachment.deploy](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.execution](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.run_locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.run_samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.s3logs_cw](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.s3logs_firehose](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.samhsa_regression_scheduler](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.service_connect](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_iam_role_policy_attachment.service_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/iam_role_policy_attachment) | resource |
| [aws_kinesis_firehose_delivery_stream.s3logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/kinesis_firehose_delivery_stream) | resource |
| [aws_lambda_function.locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function) | resource |
| [aws_lambda_function.samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function) | resource |
| [aws_lambda_function.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function) | resource |
| [aws_lambda_function_event_invoke_config.locust_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function_event_invoke_config) | resource |
| [aws_lambda_function_event_invoke_config.samhsa_hook](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lambda_function_event_invoke_config) | resource |
| [aws_lb.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lb) | resource |
| [aws_lb_listener.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lb_listener) | resource |
| [aws_lb_target_group.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/lb_target_group) | resource |
| [aws_route53_record.this](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/route53_record) | resource |
| [aws_scheduler_schedule.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/scheduler_schedule) | resource |
| [aws_scheduler_schedule_group.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/scheduler_schedule_group) | resource |
| [aws_security_group.lb](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/security_group) | resource |
| [aws_security_group.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/security_group) | resource |
| [aws_security_group.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/security_group) | resource |
| [aws_service_discovery_http_namespace.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/service_discovery_http_namespace) | resource |
| [aws_vpc_security_group_egress_rule.server_allow_all_traffic_ipv4](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_egress_rule) | resource |
| [aws_vpc_security_group_ingress_rule.samhsa_regression_allow_db_access](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_ingress_rule) | resource |
| [aws_vpc_security_group_ingress_rule.server_allow_db_access](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_ingress_rule) | resource |
| [aws_vpc_security_group_ingress_rule.server_allow_tls_nlb](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/resources/vpc_security_group_ingress_rule) | resource |
| [archive_file.locust_hook_src](https://registry.terraform.io/providers/hashicorp/archive/2.8.1/docs/data-sources/file) | data source |
| [archive_file.samhsa_hook_src](https://registry.terraform.io/providers/hashicorp/archive/2.8.1/docs/data-sources/file) | data source |
| [aws_acmpca_certificate_authority.pace](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/acmpca_certificate_authority) | data source |
| [aws_ec2_managed_prefix_list.vpn](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ec2_managed_prefix_list) | data source |
| [aws_ecr_image.datadog_agent](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_image) | data source |
| [aws_ecr_image.log_router](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_image) | data source |
| [aws_ecr_image.samhsa_regression](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_image) | data source |
| [aws_ecr_image.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_image) | data source |
| [aws_ecr_repository.datadog_agent](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_repository) | data source |
| [aws_ecr_repository.log_router](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_repository) | data source |
| [aws_ecr_repository.server](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecr_repository) | data source |
| [aws_ecs_cluster.main](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ecs_cluster) | data source |
| [aws_iam_policy.lambda_vpc_access_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy) | data source |
| [aws_iam_policy_document.deploy_ecs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.deploy_elbv2](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.deploy_iam](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.dynamodb](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.execution_ecr](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.execution_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.execution_secrets](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.locust_hook_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.locust_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.locust_hook_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.rds](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.run_locust_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.run_samhsa_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.s3logs_cw_assume](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.s3logs_cw_firehose](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.s3logs_firehose_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.s3logs_firehose_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.s3logs_firehose_s3](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_hook_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_hook_lambda](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_hook_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_regression_kms](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_regression_logs](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.samhsa_regression_ssm](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.server_metrics](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.service_assume_role](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.service_connect_pca](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.service_connect_secrets_manager](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_iam_policy_document.ssm_params](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/iam_policy_document) | data source |
| [aws_lambda_function.run_locust](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/lambda_function) | data source |
| [aws_lambda_layer_version.powertools](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/lambda_layer_version) | data source |
| [aws_network_interface.load_balancer](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/network_interface) | data source |
| [aws_network_interfaces.load_balancer](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/network_interfaces) | data source |
| [aws_ram_resource_share.pace_ca](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ram_resource_share) | data source |
| [aws_rds_cluster.main](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/rds_cluster) | data source |
| [aws_route53_zone.parent_env](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/route53_zone) | data source |
| [aws_secretsmanager_secret_version.cdap_kms_key_arn](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/secretsmanager_secret_version) | data source |
| [aws_security_groups.aurora_cluster](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/security_groups) | data source |
| [aws_ssm_parameter.zone_name](https://registry.terraform.io/providers/hashicorp/aws/6.75.0/docs/data-sources/ssm_parameter) | data source |
| [external_external.lb_listener_default_rule](https://registry.terraform.io/providers/hashicorp/external/2.4.2/docs/data-sources/external) | data source |

<!--WARNING: GENERATED CONTENT with terraform-docs.
     Regenerate with 'just tofu-docs'.
     Manually updating sections between TF_DOCS tags may be overwritten.
     Look at the repository root .terraform-docs.yml for configuration.
     See https://terraform-docs.io/user-guide/configuration/ for more information.
-->
## Outputs

No outputs.
<!-- END_TF_DOCS -->
