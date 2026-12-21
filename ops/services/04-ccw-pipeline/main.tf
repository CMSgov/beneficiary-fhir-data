module "terraservice" {
  source = "../../terraform-modules/bfd/bfd-terraservice"

  service              = local.service
  relative_module_root = "ops/services/04-ccw-pipeline"
  subnet_layers        = ["public", "private"]
}

locals {
  service = "ccw-pipeline"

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
  app_subnets              = module.terraservice.subnets_map["private"]
  data_subnets             = module.terraservice.subnets_map["private"]

  is_prod = local.env == "prod"

  name_prefix = "bfd-${local.env}-${local.service}"

  pipeline_repository_name = coalesce(var.pipeline_repository_override, "bfd-pipeline-app")
  pipeline_image_tag       = coalesce(var.pipeline_image_tag_override, local.bfd_version)

  db_environment        = coalesce(var.db_environment_override, local.env)
  db_cluster_identifier = "bfd-${local.db_environment}-aurora-cluster"
  rds_writer_az         = module.data_db_writer_instance.writer.availability_zone
  # ECS Fargate does not allow specifying the AZ, but it does allow for specifying the subnet. So,
  # we can control which AZ the pipeline service/task is placed into by filtering the list of
  # subnets by AZ
  writer_adjacent_subnets = [for subnet in local.data_subnets : subnet.id if subnet.availability_zone == local.rds_writer_az]

  ccw_ssm_hierarchies = [
    "/bfd/${local.env}/${local.service}/sensitive/",
    "/bfd/${local.env}/${local.service}/nonsensitive/",
    "/bfd/${local.env}/common/nonsensitive/",
  ]
  ccw_cpu                          = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/resources/cpu"])
  ccw_memory                       = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/resources/memory"])
  ccw_disk_size                    = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/resources/disk_size"])
  ccw_capacity_provider_strategies = module.data_strategies.strategies
  ccw_loader_thread_multiple       = 3
  ccw_thread_multiple_claims       = 25
}

module "log_group_ccw_messages" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/${local.service}/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "bucket_ccw" {
  source = "../../terraform-modules/general/secure-bucket"

  bucket_kms_key_arn = local.env_key_arn
  bucket_name        = !local.is_ephemeral_env ? local.name_prefix : null
  bucket_prefix      = local.is_ephemeral_env ? local.name_prefix : null
  force_destroy      = local.is_ephemeral_env

  ssm_param_name = "/bfd/${local.env}/${local.service}/nonsensitive/bucket"
}

module "task_definition" {
  source = "../../terraform-modules/bfd/bfd-falcon-ecs-task-definition"

  task_family = local.name_prefix
  task_cpu    = tonumber(local.ccw_cpu)
  task_memory = tonumber(local.ccw_memory)

  bfd_env      = local.env
  cluster_name = data.aws_ecs_cluster.main.cluster_name

  execution_role_arn = aws_iam_role.ccw_execution.arn
  task_role_arn      = aws_iam_role.ccw_task.arn
  iam_path           = local.iam_path

  platform_kms_key_arn = local.platform_key_arn

  container_name                  = local.service
  container_image_repository_name = local.pipeline_repository_name
  container_image_tag             = local.pipeline_image_tag

  environment = [
    { name = "TZ", value = "UTC" },
    {
      name = "JDK_JAVA_OPTIONS"
      value = join(" ", [
        "-XX:+UseContainerSupport",
        "-XX:MaxRAMPercentage=75.0",
        "-XX:+PreserveFramePointer",
        "-XX:+UseStringDeduplication"
      ])
    },
    { name = "BFD_ENV_NAME", value = local.env },
    { name = "BFD_CCW_JOB_ENABLED", value = "true" },
    {
      name = "BFD_DB_URL"
      value = join("", [
        "jdbc:postgresql://",
        module.data_db_writer_instance.writer.endpoint,
        "/fhirdb?logServerErrorDetail=false",
      ])
    },
    { name = "BFD_CCW_S3_BUCKET_NAME", value = module.bucket_ccw.bucket.bucket },
    {
      name = "BFD_LOADER_THREAD_COUNT"
      value = tostring(
        max(floor(local.ccw_cpu / 1000), 1) * local.ccw_loader_thread_multiple
      )
    },
    {
      name = "BFD_CCW_JOB_CLAIMS_LOADER_THREAD_COUNT"
      value = tostring(
        max(floor(local.ccw_cpu / 1000), 1) * local.ccw_thread_multiple_claims
      )
    },
    {
      name = "CONFIG_SETTINGS_JSON"
      value = jsonencode(
        {
          ssmHierarchies = local.ccw_ssm_hierarchies
        }
      )
    },
  ]

  container_resources = { cpu = 0 }
  stop_timeout        = 120

  log_configuration = {
    driver        = "awslogs"
    log_group     = module.log_group_ccw_messages.name
    stream_prefix = "messages"
    buffer = {
      max_buffer_size = "25m"
      mode            = "non-blocking"
    }
  }

  ephemeral_storage_size_gib = tonumber(local.ccw_disk_size)

  tags = {
    "${local.service}.image_tag" = local.pipeline_image_tag
  }
}

resource "aws_security_group" "ccw" {
  name                   = "${local.name_prefix}-sg"
  description            = "Allow ${local.service} egress anywhere"
  vpc_id                 = local.vpc.id
  tags                   = { Name = "${local.name_prefix}-sg" }
  revoke_rules_on_delete = true
}

resource "aws_vpc_security_group_egress_rule" "ccw_allow_all_traffic_ipv4" {
  security_group_id = aws_security_group.ccw.id
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "-1" # semantically equivalent to all ports
}

resource "aws_vpc_security_group_ingress_rule" "ccw_allow_db_access" {
  security_group_id            = data.aws_security_group.aurora_cluster.id
  referenced_security_group_id = aws_security_group.ccw.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "TCP"
  description                  = "Grants ${local.env} ${local.service} ECS task containers access to the ${local.env} database"
}
