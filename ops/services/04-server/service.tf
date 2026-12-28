locals {
  db_environment        = coalesce(var.db_environment_override, local.env)
  db_cluster_identifier = "bfd-${local.db_environment}-aurora-cluster"

  certstores_repository_default = "bfd-platform-mount-certstores"
  certstores_repository_name    = coalesce(var.certstores_repository_override, local.certstores_repository_default)
  log_router_repository_default = "bfd-platform-server-fluent-bit"
  log_router_repository_name    = coalesce(var.log_router_repository_override, local.log_router_repository_default)
  server_repository_name        = coalesce(var.server_repository_override, "bfd-server")
  certstores_image_tag          = coalesce(var.certstores_image_tag_override, local.bfd_version)
  log_router_image_tag          = coalesce(var.log_router_image_tag_override, local.bfd_version)
  server_image_tag              = coalesce(var.server_image_tag_override, local.bfd_version)
  adot_collector_image_tag = nonsensitive(regex(
    ":(?P<tag>[^:@/]+)(?:@.*)?$",
    data.aws_ssm_parameter.adot_collector_image.value
  ).tag)

  server_truststore_path              = "/data/${local.truststore_filename}"
  server_keystore_path                = "/data/${local.keystore_filename}"
  server_port                         = nonsensitive(local.ssm_config["/bfd/${local.service}/service_port"])
  server_min_capacity                 = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/capacity/min"])
  server_max_capacity                 = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/capacity/max"])
  server_capacity_provider_strategies = module.data_strategies.strategies
  server_cpu                          = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/resources/cpu"])
  server_memory                       = nonsensitive(local.ssm_config["/bfd/${local.service}/ecs/resources/memory"])
  server_ssm_hierarchies = [
    "/bfd/${local.env}/${local.service}/sensitive/",
    "/bfd/${local.env}/${local.service}/nonsensitive/",
    "/bfd/${local.env}/common/nonsensitive/",
  ]
  server_protocol             = "tcp"
  server_healthcheck_pem_path = "/data/healthcheck.pem"
  server_healthcheck_bene_id  = nonsensitive(local.ssm_config["/bfd/${local.service}/heathcheck/testing_bene_id"])
  server_healthcheck_uri      = "https://localhost:${local.server_port}/v2/fhir/ExplanationOfBenefit/?_format=application%2Ffhir%2Bjson&patient=${local.server_healthcheck_bene_id}"
}

data "aws_rds_cluster" "main" {
  cluster_identifier = local.db_cluster_identifier
}

data "aws_ecs_cluster" "main" {
  cluster_name = "bfd-${local.env}-cluster"
}

module "data_strategies" {
  source = "../../terraform-modules/bfd/bfd-data-ecs-strategies"

  service      = local.service
  ssm_config   = local.ssm_config
  cluster_name = data.aws_ecs_cluster.main.cluster_name
}

data "aws_ssm_parameter" "adot_collector_image" {
  name = "/bfd/platform/otel-collector/nonsensitive/image"
}

data "aws_ecr_repository" "certstores" {
  name = local.certstores_repository_name
}

data "aws_ecr_image" "certstores" {
  repository_name = data.aws_ecr_repository.certstores.name
  image_tag       = local.certstores_image_tag
}

data "aws_ecr_repository" "log_router" {
  name = local.log_router_repository_name
}

data "aws_ecr_image" "log_router" {
  repository_name = data.aws_ecr_repository.log_router.name
  image_tag       = local.log_router_image_tag
}

data "aws_ecr_repository" "server" {
  name = local.server_repository_name
}

module "log_group_certstores_messages" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/certstores/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "log_group_log_router_messages" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/log_router/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "log_group_server_messages" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/${local.service}/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "log_group_server_access" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/${local.service}/access"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "log_group_adot_messages" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/adot/messages"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "log_group_adot_metrics" {
  source       = "../../terraform-modules/general/high-retention-log-group"
  name         = "/aws/ecs/${data.aws_ecs_cluster.main.cluster_name}/${local.service}/adot/metrics"
  kms_key_id   = local.env_key_arn
  skip_destroy = true
}

module "task_definition" {
  source = "../../terraform-modules/bfd/bfd-falcon-ecs-task-definition"

  task_family = local.name_prefix
  task_cpu    = tonumber(local.server_cpu)
  task_memory = tonumber(local.server_memory)

  bfd_env      = local.env
  cluster_name = data.aws_ecs_cluster.main.cluster_name

  execution_role_arn = aws_iam_role.execution_role.arn
  task_role_arn      = aws_iam_role.service_role.arn
  iam_path           = local.iam_path

  platform_kms_key_arn = local.platform_key_arn

  container_name                  = local.service
  container_image_repository_name = local.server_repository_name
  container_image_tag             = local.server_image_tag

  environment = [
    {
      name = "JDK_JAVA_OPTIONS"
      value = join(" ", [
        "-Dlogback.configurationFile=all-stdout.logback.xml",
        "-XX:+UseContainerSupport",
        "-XX:+AlwaysPreTouch",
        "-Xms${floor(local.server_memory * 0.70)}m",
        "-Xmx${floor(local.server_memory * 0.70)}m",
        "-XX:+UseCompactObjectHeaders",
        # TODO: Re-enable when possible
        # "-XX:+UseZGC",
        "-Dnetworkaddress.cache.ttl=5",
        "-Dsun.net.inetaddr.ttl=0"
      ])
    },
    {
      name = "JAVA_TOOL_OPTIONS"
      value = join("", [
        "-javaagent:/opt/jmx_exporter/jmx_prometheus_javaagent.jar=",
        tostring(local.server_jmx_export_port),
        ":",
        local.server_jmx_export_config_path,
      ])
    },
    {
      name = "BFD_DB_URL"
      value = join("", [
        "jdbc:postgresql://",
        data.aws_rds_cluster.main.reader_endpoint,
        ":5432/fhirdb?logServerErrorDetail=false",
      ])
    },
    { name = "BFD_ENV_NAME", value = local.env },
    { name = "BFD_PATHS_FILES_KEYSTORE", value = local.server_keystore_path },
    { name = "BFD_PATHS_FILES_TRUSTSTORE", value = local.server_truststore_path },
    { name = "BFD_PORT", value = local.server_port },
    {
      name = "CONFIG_SETTINGS_JSON"
      value = jsonencode(
        {
          ssmHierarchies = local.server_ssm_hierarchies
        }
      )
    },
    { name = "TZ", value = "UTC" },
  ]

  port_mappings = [
    {
      containerPort = tonumber(local.server_port)
      hostPort      = tonumber(local.server_port)
      name          = "${local.service}-${local.server_port}-${local.server_protocol}"
      protocol      = local.server_protocol
    },
    {
      containerPort = local.server_jmx_export_port
      name          = "prometheus-jmx"
      hostPort      = local.server_jmx_export_port
      protocol      = "tcp"
    },
  ]

  mount_points = [
    {
      sourceVolume  = "certstores"
      containerPath = "/data"
      readOnly      = true
    },
  ]

  container_depends_on = [{
    containerName = "certstores"
    condition     = "COMPLETE"
  }]

  health_check = {
    command = [
      "CMD-SHELL",
      join("", [
        "curl --silent --insecure --cert '",
        local.server_healthcheck_pem_path,
        "' --output /dev/null --fail '",
        local.server_healthcheck_uri,
        "' || exit 1",
      ]),
    ]
    interval    = 10
    timeout     = 10
    retries     = 6
    startPeriod = 60
  }

  container_resources = { cpu = 0 }
  stop_timeout        = 120
  log_configuration   = { driver = "awsfirelens" }

  volumes = [
    "certstores",
    "tmp_log_router",
  ]

  tags = {
    "${local.service}.image_tag" = local.server_image_tag
    "certstores.image_tag"       = local.certstores_image_tag
    "log_router.image_tag"       = local.log_router_image_tag
    "adot-collector.image_tag"   = local.adot_collector_image_tag
  }

  sidecars = [
    {
      name      = "certstores"
      image     = data.aws_ecr_image.certstores.image_uri
      essential = false
      cpu       = 0
      environment = [
        { name = "BFD_ENV", value = local.env },
        { name = "BUCKET", value = module.bucket_certstores.bucket.bucket },
        { name = "TRUSTSTORE_KEY", value = local.truststore_s3_key },
        { name = "KEYSTORE_KEY", value = local.keystore_s3_key },
        { name = "TRUSTSTORE_OUTPUT_PATH", value = local.server_truststore_path },
        { name = "KEYSTORE_OUTPUT_PATH", value = local.server_keystore_path },
        { name = "HEALTHCHECK_CERT_OUTPUT_PATH", value = local.server_healthcheck_pem_path },
        { name = "REGION", value = local.region },
      ]
      logConfiguration = {
        driver        = "awslogs"
        log_group     = module.log_group_certstores_messages.name
        stream_prefix = "messages"
        buffer = {
          max_buffer_size = "25m"
          mode            = "non-blocking"
        }
      }
      tmpfs = [
        {
          containerPath = "/tmp"
          size          = 32
          mountOptions  = ["uid=1001", "gid=1001"]
        }
      ]
      mountPoints = [{
        containerPath = "/data"
        readOnly      = false
        sourceVolume  = "certstores"
      }]
      readonlyRootFilesystem = true
    },
    {
      name      = "adot-collector"
      image     = nonsensitive(data.aws_ssm_parameter.adot_collector_image.value)
      essential = false
      dependsOn = [{
        containerName = local.service
        condition     = "HEALTHY"
      }]
      environment = [
        {
          name = "ADOT_CONFIG"
          value = templatefile(
            "${path.module}/adot/collector.yaml",
            {
              cluster_name   = data.aws_ecs_cluster.main.cluster_name
              log_group_name = module.log_group_adot_metrics.name
              region         = local.region
              service        = local.service
              name_prefix    = local.name_prefix
              port           = local.server_jmx_export_port
            }
          )
        },
      ]
      command                = ["--config=env:ADOT_CONFIG"]
      readonlyRootFilesystem = true
      logConfiguration = {
        driver        = "awslogs"
        log_group     = module.log_group_adot_messages.name
        stream_prefix = "messages"
      }
    },
    {
      name              = "log_router"
      image             = data.aws_ecr_image.log_router.image_uri
      essential         = true
      cpu               = max(min(1024, floor(0.05 * local.server_cpu)), 256)
      memoryReservation = max(min(1024, floor(0.08 * local.server_memory)), 256)
      memory            = max(min(1024, floor(0.10 * local.server_memory)), 312)
      user              = "0"
      environment = [
        { name = "AWS_REGION", value = local.region },
        { name = "MESSAGES_LOG_GROUP", value = module.log_group_server_messages.name },
        { name = "ACCESS_LOG_GROUP", value = module.log_group_server_access.name },
      ]
      firelensConfiguration = {
        type = "fluentbit"
        options = {
          "config-file-type"        = "file"
          "config-file-value"       = "/server-fluentbit.conf"
          "enable-ecs-log-metadata" = "false"
        }
      }
      logConfiguration = {
        driver        = "awslogs"
        log_group     = module.log_group_log_router_messages.name
        stream_prefix = "messages"
        buffer = {
          max_buffer_size = "25m"
          mode            = "non-blocking"
        }
      }
      mountPoints = [{
        containerPath = "/tmp"
        readOnly      = false
        sourceVolume  = "tmp_log_router"
      }]
      readonlyRootFilesystem = true
    },
  ]
}

resource "aws_security_group" "server" {
  name        = "${local.name_prefix}-sg"
  description = "Allow igress from NLBs to ${local.service} ECS service containers; egress anywhere"
  vpc_id      = local.vpc.id
  tags        = { Name = "${local.name_prefix}-sg" }
}

resource "aws_vpc_security_group_ingress_rule" "server_allow_tls_nlb" {
  for_each = local.listeners

  security_group_id            = aws_security_group.server.id
  referenced_security_group_id = aws_security_group.lb[each.key].id
  from_port                    = local.server_port
  ip_protocol                  = local.server_protocol
  to_port                      = local.server_port
}

resource "aws_vpc_security_group_egress_rule" "server_allow_all_traffic_ipv4" {
  security_group_id = aws_security_group.server.id
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "-1" # semantically equivalent to all ports
}

data "aws_security_groups" "aurora_cluster" {
  filter {
    name = "tag:Name"
    values = toset([
      local.db_cluster_identifier,
      "bfd-${local.parent_env}-aurora-cluster"
    ])
  }
  filter {
    name   = "vpc-id"
    values = [local.vpc.id]
  }
}

resource "aws_vpc_security_group_ingress_rule" "server_allow_db_access" {
  for_each = toset(data.aws_security_groups.aurora_cluster.ids)

  security_group_id            = each.value
  referenced_security_group_id = aws_security_group.server.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "TCP"
  description                  = "Grants ${local.env} ${local.service} ECS service containers access to the ${local.env} database"
}

resource "aws_ecs_service" "server" {
  depends_on = [aws_s3_object.keystore, aws_s3_object.truststore]

  lifecycle {
    ignore_changes = [task_definition, desired_count, load_balancer, capacity_provider_strategy]
  }

  cluster                            = data.aws_ecs_cluster.main.arn
  availability_zone_rebalancing      = "ENABLED"
  deployment_maximum_percent         = 200
  deployment_minimum_healthy_percent = 100
  desired_count                      = local.server_min_capacity
  enable_ecs_managed_tags            = true
  health_check_grace_period_seconds  = 0
  name                               = local.service
  propagate_tags                     = "TASK_DEFINITION"
  scheduling_strategy                = "REPLICA"
  task_definition                    = module.task_definition.task_definition_arn
  triggers                           = {}

  load_balancer {
    target_group_arn = aws_lb_target_group.this[0].arn
    container_name   = local.service
    container_port   = local.server_port
  }

  dynamic "capacity_provider_strategy" {
    for_each = local.server_capacity_provider_strategies
    content {
      capacity_provider = capacity_provider_strategy.value.capacity_provider
      base              = capacity_provider_strategy.value.base
      weight            = capacity_provider_strategy.value.weight
    }
  }

  deployment_controller {
    type = "CODE_DEPLOY"
  }

  network_configuration {
    assign_public_ip = false
    security_groups  = [aws_security_group.server.id]
    subnets          = local.app_subnet_ids
  }
}

resource "aws_appautoscaling_target" "server" {
  max_capacity       = local.server_max_capacity
  min_capacity       = local.server_min_capacity
  resource_id        = "service/${data.aws_ecs_cluster.main.cluster_name}/${aws_ecs_service.server.name}"
  scalable_dimension = "ecs:service:DesiredCount"
  service_namespace  = "ecs"
}

resource "aws_appautoscaling_policy" "server_track_cpu" {
  name               = "${local.name_prefix}-cpu-scaling"
  policy_type        = "TargetTrackingScaling"
  resource_id        = aws_appautoscaling_target.server.resource_id
  scalable_dimension = aws_appautoscaling_target.server.scalable_dimension
  service_namespace  = aws_appautoscaling_target.server.service_namespace

  target_tracking_scaling_policy_configuration {
    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }

    target_value       = 50
    scale_in_cooldown  = 300
    scale_out_cooldown = 60
  }
}
