locals {
  falcon_image_repository_name = "bfd-platform-crowdstrike-falcon"
  falcon_init_name             = "crowdstrike-falcon-init-container"

  falcon_volume_name            = "crowdstrike-falcon-volume"
  falcon_mount_path             = "/tmp/CrowdStrike"
  falcon_private_container_path = "/tmp/CrowdStrike-private"

  wrapped_container_names = concat(
    [var.container_name],
    [for sidecar in var.sidecars : sidecar.name]
  )

  # One `<name>.image_tag` tag per wrapped container, derived from the image
  # inputs. Added to caller-supplied tags; the derived values take precedence
  # so each tag always names the image actually pulled.
  image_tag_tags = merge(
    { "${var.container_name}.image_tag" = var.container_image_tag },
    { for sidecar in var.sidecars : "${sidecar.name}.image_tag" => sidecar.image_tag }
  )

  # One tmp volume per wrapped container, mounted at /tmp. Each volume is
  # initialized from its own container's image, so ownership and mode match
  # that container's user regardless of container start order.
  tmp_volume_names = {
    for name in local.wrapped_container_names : name => "tmp-${name}"
  }

  # One private Falcon volume per wrapped container, mounted by the init container
  # at a per-container init path and by the wrapped container at /tmp/CrowdStrike-private.
  falcon_private_volume_names = {
    for name in local.wrapped_container_names : name => "crowdstrike-private-${name}"
  }

  falcon_cid_ssm_parameter_path = join("", [
    "/bfd/platform/common/sensitive/crowdstrike_falcon/",
    "cid",
  ])
  falcon_provisioning_token_ssm_parameter_path = join("", [
    "/bfd/platform/common/sensitive/crowdstrike_falcon/",
    "provisioning_token",
  ])

  falcon_init_command = join(" && ", concat(
    [
      "chmod u+rwx ${local.falcon_mount_path}",
      "mkdir -p ${local.falcon_mount_path}/rootfs/lib",
      "cp /lib/ld-linux-aarch64.so.1 ${local.falcon_mount_path}/rootfs/lib/",
      "cp -r /bin /etc /lib64 /usr /entrypoint-ecs.sh ${local.falcon_mount_path}/rootfs",
      "chmod -R a=rX ${local.falcon_mount_path}",
    ],
    [for name in local.wrapped_container_names : "chmod -R a=rwX /tmp/CrowdStrike-private-${name}"]
  ))

  # ARM64 dynamic-loader prefix from the CMS patching utility output. The init command above
  # copies the aarch64 loader into rootfs/lib so this prefix can call it.
  falcon_entrypoint_prefix = [
    "${local.falcon_mount_path}/rootfs/lib/ld-linux-aarch64.so.1",
    "--library-path",
    "${local.falcon_mount_path}/rootfs/lib64",
    "${local.falcon_mount_path}/rootfs/bin/bash",
    "${local.falcon_mount_path}/rootfs/entrypoint-ecs.sh",
  ]

  # Environment variables the sensor uses.
  falcon_env_cid   = "FALCONCTL_OPT_CID"
  falcon_env_token = "FALCONCTL_OPT_PROVISIONING_TOKEN"
  falcon_env_tags  = "FALCONCTL_OPT_TAGS"

  # CMS requires <app>,<env>,<cluster>. We add the container name which is, typically,
  # either the ECS Service or the Task Group name for further diambiguation.
  falcon_tags = join(",", ["BFD", var.bfd_env, var.cluster_name, var.container_name])

  container_image_config = jsondecode(data.external.app_image_config.result.json)
  container_entrypoint   = local.container_image_config.entrypoint
  container_command      = local.container_image_config.command

  sidecar_image_configs = {
    for name, config in data.external.sidecar_image_config : name => jsondecode(config.result.json)
  }

  # Image Cmd per sidecar, or null when the image declares none.
  sidecar_image_cmds = {
    for name, config in local.sidecar_image_configs :
    name => length(config.command) > 0 ? config.command : null
  }

  # Resolved command per sidecar. A caller-supplied command takes precedence,
  # otherwise the image's Cmd. ECS drops the image Cmd when entryPoint is set,
  # so it must be reproduced here.
  sidecar_cmds = {
    for sidecar in var.sidecars :
    sidecar.name => length(sidecar.command) > 0 ? sidecar.command : (
      local.sidecar_image_cmds[sidecar.name]
    )
  }
  wrapped_container_entrypoint = concat(
    local.falcon_entrypoint_prefix,
    local.container_entrypoint
  )

  firelens_buffer_limit = "2097152"

  normalized_log_configurations = {
    for entry in concat(
      [{ name = var.container_name, config = var.log_configuration }],
      [
        for sidecar in var.sidecars :
        { name = sidecar.name, config = sidecar.logConfiguration }
        if sidecar.logConfiguration != null
      ]
    ) :
    entry.name => merge(
      { logDriver = entry.config.driver },
      entry.config.driver == "awsfirelens" ? {
        options = { "log-driver-buffer-limit" = local.firelens_buffer_limit }
      } : {},
      entry.config.driver == "awslogs" ? {
        options = {
          for key, value in {
            "awslogs-group"         = entry.config.log_group
            "awslogs-stream-prefix" = entry.config.stream_prefix
            "awslogs-region"        = data.aws_region.current.region
            "max-buffer-size"       = try(entry.config.buffer.max_buffer_size, null)
            mode                    = try(entry.config.buffer.mode, null)
          } : key => value if value != null
        }
      } : {}
    )
  }

  normalized_port_mappings = [
    for mapping in var.port_mappings : {
      for key, value in mapping : key => value if value != null
    }
  ]

  normalized_tmpfs = [
    for tmpfs in var.tmpfs : {
      for key, value in {
        containerPath = tmpfs.containerPath
        size          = tmpfs.size
        mountOptions  = ["uid=1001", "gid=1001"]
      } : key => value if value != null
    }
  ]

  normalized_health_check = var.health_check != null ? {
    for key, value in var.health_check : key => value if value != null
  } : null

  normalized_sidecars = [
    for sidecar in var.sidecars : {
      for key, value in {
        name      = sidecar.name
        image     = data.aws_ecr_image.sidecar[sidecar.name].image_uri
        essential = sidecar.essential

        entryPoint = concat(
          local.falcon_entrypoint_prefix,
          local.sidecar_image_configs[sidecar.name].entrypoint
        )
        command = local.sidecar_cmds[sidecar.name]

        environment = concat(
          sidecar.environment,
          [{ name = local.falcon_env_tags, value = local.falcon_tags }]
        )
        secrets = concat(
          sidecar.secrets,
          [
            {
              name      = local.falcon_env_cid
              valueFrom = data.aws_ssm_parameter.falcon_cid.arn
            },
            {
              name      = local.falcon_env_token
              valueFrom = data.aws_ssm_parameter.falcon_provisioning_token.arn
            },
          ]
        )
        mountPoints = concat(
          sidecar.mountPoints,
          [
            {
              sourceVolume  = local.tmp_volume_names[sidecar.name]
              containerPath = "/tmp"
              readOnly      = false
            },
            {
              sourceVolume  = local.falcon_volume_name
              containerPath = local.falcon_mount_path
              readOnly      = true
            },
            {
              sourceVolume  = local.falcon_private_volume_names[sidecar.name]
              containerPath = local.falcon_private_container_path
              readOnly      = false
            },
          ]
        )
        portMappings = []
        # The init container must complete before any wrapped container starts.
        dependsOn = concat(
          [{ containerName = local.falcon_init_name, condition = "SUCCESS" }],
          sidecar.dependsOn
        )

        readonlyRootFilesystem = sidecar.readonlyRootFilesystem

        systemControls = []
        volumesFrom    = []

        user              = sidecar.user
        cpu               = sidecar.cpu
        memory            = sidecar.memory
        memoryReservation = sidecar.memoryReservation

        healthCheck = sidecar.healthCheck != null ? {
          for health_key, health_value in sidecar.healthCheck :
          health_key => health_value if health_value != null
        } : null

        firelensConfiguration = sidecar.firelensConfiguration

        logConfiguration = sidecar.logConfiguration != null ? (
          local.normalized_log_configurations[sidecar.name]
        ) : null

        linuxParameters = {
          for key, value in {
            # AWS adds an empty drop array when only add is set.
            capabilities = { add = ["SYS_PTRACE"], drop = [] }
            tmpfs = length(sidecar.tmpfs) > 0 ? [
              for tmpfs in sidecar.tmpfs : {
                for tmpfs_key, tmpfs_value in {
                  containerPath = tmpfs.containerPath
                  size          = tmpfs.size
                  mountOptions  = tmpfs.mountOptions
                } : tmpfs_key => tmpfs_value if tmpfs_value != null
              }
            ] : null
          } : key => value if value != null
        }
      } : key => value if value != null
    }
  ]

  # Fargate reserves the init container's CPU and memory reservations for the Task's entire
  # lifetime, so we give the init container the absolute minimum.
  # Note that this does not mean these resource allocations are gone for the lifetime of the
  # Task. Once the init container stops, these reservations are available to the main
  # container again.
  falcon_init_cpu          = 256
  falcon_init_memory       = 512
  falcon_init_start_period = 120

  falcon_init_container = {
    name      = local.falcon_init_name
    image     = data.aws_ecr_image.falcon.image_uri
    essential = false
    user      = "0:0"
    cpu       = local.falcon_init_cpu
    memory    = local.falcon_init_memory

    entryPoint = ["/bin/bash", "-c", local.falcon_init_command]

    mountPoints = concat(
      [{
        containerPath = local.falcon_mount_path
        sourceVolume  = local.falcon_volume_name
        readOnly      = false
      }],
      [for name in local.wrapped_container_names : {
        containerPath = "/tmp/CrowdStrike-private-${name}"
        sourceVolume  = local.falcon_private_volume_names[name]
        readOnly      = false
      }]
    )

    startTimeout           = local.falcon_init_start_period
    readonlyRootFilesystem = true

    environment    = []
    secrets        = []
    portMappings   = []
    systemControls = []
    volumesFrom    = []
  }

  container_mount_points = concat(
    var.mount_points,
    [
      {
        sourceVolume  = local.tmp_volume_names[var.container_name]
        containerPath = "/tmp"
        readOnly      = false
      },
      {
        sourceVolume  = local.falcon_volume_name
        containerPath = local.falcon_mount_path
        readOnly      = true
      },
      {
        sourceVolume  = local.falcon_private_volume_names[var.container_name]
        containerPath = local.falcon_private_container_path
        readOnly      = false
      },
    ]
  )

  container_linux_parameters = {
    for key, value in {
      # AWS adds an empty drop array when only add is set.
      capabilities = { add = ["SYS_PTRACE"], drop = [] }
      tmpfs        = length(local.normalized_tmpfs) > 0 ? local.normalized_tmpfs : null
    } : key => value if value != null
  }

  main_container = {
    for key, value in {
      name      = var.container_name
      image     = data.aws_ecr_image.app.image_uri
      essential = true

      entryPoint = local.wrapped_container_entrypoint

      environment = concat(
        var.environment,
        [{ name = local.falcon_env_tags, value = local.falcon_tags }]
      )
      secrets = concat(
        var.secrets,
        [
          {
            name      = local.falcon_env_cid
            valueFrom = data.aws_ssm_parameter.falcon_cid.arn
          },
          {
            name      = local.falcon_env_token
            valueFrom = data.aws_ssm_parameter.falcon_provisioning_token.arn
          },
        ]
      )

      portMappings = local.normalized_port_mappings
      mountPoints  = local.container_mount_points

      dependsOn = concat(
        [{ containerName = local.falcon_init_name, condition = "SUCCESS" }],
        var.container_depends_on
      )

      linuxParameters        = local.container_linux_parameters
      readonlyRootFilesystem = true
      logConfiguration       = local.normalized_log_configurations[var.container_name]

      systemControls = []
      volumesFrom    = []

      command           = length(local.container_command) > 0 ? local.container_command : null
      cpu               = try(var.container_resources.cpu, null)
      memory            = try(var.container_resources.memory, null)
      memoryReservation = try(var.container_resources.memoryReservation, null)
      stopTimeout       = var.stop_timeout
      healthCheck       = local.normalized_health_check
    } : key => value if value != null
  }

  volume_names = sort(distinct(concat(
    [local.falcon_volume_name],
    values(local.tmp_volume_names),
    values(local.falcon_private_volume_names),
    var.volumes
  )))
}

resource "aws_ecs_task_definition" "task" {
  depends_on = [aws_iam_role_policy_attachment.falcon]

  lifecycle {
    create_before_destroy = true
  }

  family                   = var.task_family
  requires_compatibilities = ["FARGATE"]
  execution_role_arn       = var.execution_role_arn
  task_role_arn            = var.task_role_arn
  track_latest             = false
  pid_mode                 = var.pid_mode

  network_mode = "awsvpc"
  cpu          = var.task_cpu
  memory       = var.task_memory

  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }

  dynamic "ephemeral_storage" {
    for_each = var.ephemeral_storage_size_gib != null ? [var.ephemeral_storage_size_gib] : []
    content {
      size_in_gib = ephemeral_storage.value
    }
  }

  dynamic "volume" {
    for_each = local.volume_names
    content {
      name                = volume.value
      configure_at_launch = false
    }
  }

  tags = merge(var.tags, local.image_tag_tags, {
    "falcon.image_tag" = var.falcon_image_tag
  })

  container_definitions = jsonencode(concat(
    [local.falcon_init_container, local.main_container],
    local.normalized_sidecars
  ))
}
