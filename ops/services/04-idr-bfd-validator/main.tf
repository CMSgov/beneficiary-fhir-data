module "terraservice" {
  source = "../../terraform-modules/bfd/bfd-terraservice"

  service              = local.service
  relative_module_root = "ops/services/04-idr-bfd-validator"
  subnet_layers        = ["private"]
}

locals {
  service          = "idr-bfd-validator"
  pipeline_service = "idr-pipeline"

  region                   = module.terraservice.region
  account_id               = module.terraservice.account_id
  default_tags             = module.terraservice.default_tags
  env                      = module.terraservice.env
  is_ephemeral_env         = module.terraservice.is_ephemeral_env
  bfd_version              = module.terraservice.bfd_version
  ssm_config               = module.terraservice.ssm_config
  env_key_arn              = module.terraservice.env_key_arn
  platform_key_arn         = module.terraservice.platform_key_arn
  iam_path                 = module.terraservice.default_iam_path
  permissions_boundary_arn = module.terraservice.default_permissions_boundary_arn
  vpc                      = module.terraservice.vpc
  private_subnets          = module.terraservice.subnets_map["private"]

  name_prefix = "bfd-${local.env}-${local.service}"

  container_repository_name = coalesce(var.container_repository_override, "bfd-platform-${local.service}")
  container_image_tag       = coalesce(var.container_image_tag_override, local.bfd_version)

  db_environment        = coalesce(var.db_environment_override, local.env)
  db_cluster_identifier = "bfd-${local.db_environment}-aurora-cluster"

  # Unlike other services with ECS Tasks, this Service creates Tasks that are never going to need
  # different resource limits, so we can avoid creating invariant/extraneous SSM configuration for
  # such values
  cpu       = 2048
  memory    = 4096
  disk_size = 21
  task_ssm = {
    for k, v in {
      IDR_USERNAME     = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_username"
      IDR_PRIVATE_KEY  = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_private_key"
      IDR_ACCOUNT      = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_account"
      IDR_WAREHOUSE    = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_warehouse"
      IDR_DATABASE     = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_database"
      IDR_EDP_DATABASE = "/bfd/${local.env}/${local.pipeline_service}/sensitive/idr_edp_database"
      BFD_DB_USERNAME  = "/bfd/${local.env}/${local.pipeline_service}/sensitive/db/username"
      BFD_DB_PASSWORD  = "/bfd/${local.env}/${local.pipeline_service}/sensitive/db/password"
    } : k => "arn:aws:ssm:${local.region}:${local.account_id}:parameter/${trim(v, "/")}"
  }
}

resource "aws_cloudwatch_log_group" "messages" {
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/${local.service}/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = !local.is_ephemeral_env
}

resource "aws_security_group" "this" {
  lifecycle {
    create_before_destroy = true
  }

  name_prefix            = "${local.name_prefix}-sg"
  description            = "Allow ${local.service} egress anywhere"
  vpc_id                 = local.vpc.id
  tags                   = { Name = "${local.name_prefix}-sg" }
  revoke_rules_on_delete = true
}

resource "aws_vpc_security_group_egress_rule" "allow_all_traffic_ipv4" {
  security_group_id = aws_security_group.this.id
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "-1" # semantically equivalent to all ports
}

resource "aws_vpc_security_group_ingress_rule" "allow_db_access" {
  security_group_id            = data.aws_security_group.aurora_cluster.id
  referenced_security_group_id = aws_security_group.this.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "TCP"
  description                  = "Grants ${local.env} ${local.service} ECS task containers access to the ${local.env} database"
}

module "task_definition" {
  source = "../../terraform-modules/bfd/bfd-falcon-ecs-task-definition"

  task_family = local.name_prefix
  task_cpu    = local.cpu
  task_memory = local.memory

  bfd_env      = local.env
  cluster_name = data.aws_ecs_cluster.main.cluster_name

  execution_role_arn = aws_iam_role.execution.arn
  task_role_arn      = aws_iam_role.task.arn
  iam_path           = local.iam_path

  platform_kms_key_arn = local.platform_key_arn

  container_name                  = local.service
  container_image_repository_name = local.container_repository_name
  container_image_tag             = local.container_image_tag

  environment = [
    { name = "TZ", value = "UTC" },
    { name = "UV_CACHE_DIR", value = "/tmp/.cache" },
    { name = "BFD_ENV", value = local.env },
    { name = "BFD_DB_ENDPOINT", value = data.aws_rds_cluster.main.reader_endpoint },
    { name = "IDR_STRUCTURED_LOGS", value = "1" },
    # TODO: Unexclude these tables when they work correctly
    { name = "IDR_EXCLUDE_TABLES", value = join(" ", ["idr.prior_auth", "idr.prior_auth_item"]) },
  ]

  secrets = [
    for k, v in local.task_ssm :
    {
      name      = k
      valueFrom = v
    }
  ]

  container_resources = { cpu = 0 }
  stop_timeout        = 120

  log_configuration = {
    driver        = "awslogs"
    log_group     = aws_cloudwatch_log_group.messages.name
    stream_prefix = "messages"
    buffer = {
      max_buffer_size = "25m"
      mode            = "non-blocking"
    }
  }

  ephemeral_storage_size_gib = local.disk_size

  tags = {
    "${local.service}.image_tag" = local.container_image_tag
  }
}

resource "aws_scheduler_schedule_group" "this" {
  # Only run in prod, for now
  count = local.env == "prod" ? 1 : 0

  name = "${local.name_prefix}-schedules"
}

resource "aws_scheduler_schedule" "this" {
  # Only run in prod, for now
  count      = local.env == "prod" ? 1 : 0
  depends_on = [aws_iam_role_policy_attachment.schedule]

  name       = "${local.name_prefix}-every-1-hour"
  group_name = one(aws_scheduler_schedule_group.this[*].name)

  flexible_time_window {
    mode = "OFF"
  }

  schedule_expression = "cron(0 * ? * * *)"

  target {
    arn      = data.aws_ecs_cluster.main.arn
    role_arn = aws_iam_role.schedule.arn

    ecs_parameters {
      task_definition_arn     = module.task_definition.task_definition_arn
      task_count              = 1
      group                   = local.service
      enable_ecs_managed_tags = true
      propagate_tags          = "TASK_DEFINITION"
      platform_version        = "LATEST"

      capacity_provider_strategy {
        capacity_provider = "FARGATE"
        base              = 0
        weight            = 100
      }

      network_configuration {
        assign_public_ip = false
        security_groups  = [aws_security_group.this.id]
        subnets          = local.private_subnets[*].id
      }
    }
  }
}
