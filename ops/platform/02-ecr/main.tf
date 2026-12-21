module "terraservice" {
  source = "../../terraform-modules/bfd/bfd-platform-service"

  service              = local.service
  relative_module_root = "ops/platform/02-ecr"
}

locals {
  service = "ecr"

  region       = module.terraservice.region
  account_id   = module.terraservice.account_id
  default_tags = module.terraservice.default_tags
  kms_key_arn  = module.terraservice.key_arn

  # Falcon sensor images in this repository come directly from images published to CMS
  # Artifactory. They are not built automatically, and unlike all other images they are not
  # tagged by BFD version. It has its own lifecycle policy, defined below, because the
  # shared 90-day age rule would expire the pinned sensor image.
  # TODO: Push/build the Falcon sensor image during releases in future work. The separate
  # lifecycle policy is a temporary workaround for the shared repository policy, which
  # expires images older than 90 days.
  falcon_ecr_repository = "bfd-platform-crowdstrike-falcon"

  ecr_container_repositories = toset([
    # utility container image repositories
    "bfd-platform-pipeline-ccw-manifests-verifier-lambda",
    "bfd-platform-server-load-broker",
    "bfd-platform-server-load-controller",
    "bfd-platform-server-load-node",
    "bfd-platform-server-regression",
    "bfd-platform-run-locust",
    "bfd-platform-pipeline-ccw-runner",
    "bfd-platform-consume-idr-events",
    "bfd-platform-run-idr-pipeline",
    "bfd-platform-synthea-generation",
    "bfd-platform-idr-bfd-validator",
    "bfd-platform-samhsa-regression",
    # base container image repositories
    "bfd-platform-base-python",
    "bfd-platform-base-java",
    "bfd-platform-pipeline-idr",
    # sidecar container image repositories
    "bfd-platform-mount-certstores",
    "bfd-platform-server-fluent-bit",
    "bfd-platform-server-datadog-agent",
    # application container image repositories
    "bfd-platform-idr-pipeline",
    "bfd-platform-migrator-ng",
    "bfd-db-migrator",
    "bfd-pipeline-app",
    "bfd-server",
    "bfd-server-ng",
    # local-only image repositories that exist
    # to avoid errors when building all images
    # in CI
    "bfd-platform-migrator-synthetic",

    local.falcon_ecr_repository,
  ])
}

resource "aws_ecr_repository" "this" {
  for_each = local.ecr_container_repositories

  name                 = each.value
  image_tag_mutability = "IMMUTABLE"

  encryption_configuration {
    encryption_type = "KMS"
    kms_key         = local.kms_key_arn
  }

  image_scanning_configuration {
    scan_on_push = true
  }
}

data "aws_iam_policy_document" "this" {
  statement {
    sid = "AllowAWSLambdaECRImageRetrieval"
    actions = [
      "ecr:BatchGetImage",
      "ecr:GetDownloadUrlForLayer"
    ]
    principals {
      type        = "Service"
      identifiers = ["lambda.amazonaws.com"]
    }
  }
}

resource "aws_ecr_repository_policy" "name" {
  for_each = local.ecr_container_repositories

  policy     = data.aws_iam_policy_document.this.json
  repository = aws_ecr_repository.this[each.key].name
}

resource "aws_ecr_lifecycle_policy" "this" {
  for_each = setsubtract(local.ecr_container_repositories, [local.falcon_ecr_repository])

  repository = aws_ecr_repository.this[each.key].name

  policy = jsonencode({
    rules = [
      {
        rulePriority = 1
        description  = "Expire images older than 90 days"
        selection = {
          tagStatus      = "tagged"
          countType      = "sinceImagePushed"
          countUnit      = "days"
          countNumber    = 90
          tagPatternList = ["*"]
        }
        action = {
          type = "expire"
        }
      },
      {
        rulePriority = 2
        description  = "Ensure at least one image is retained"
        selection = {
          tagStatus   = "any"
          countType   = "imageCountMoreThan"
          countNumber = 1
        }
        action = {
          type = "expire"
        }
      }
    ]
  })
}

# The Falcon sensor image is pinned by tag and is not refreshed by BFD releases, so the
# shared 90-day age rule would expire it. Keep only the newest image, regardless of age.
resource "aws_ecr_lifecycle_policy" "falcon" {
  repository = aws_ecr_repository.this[local.falcon_ecr_repository].name

  policy = jsonencode({
    rules = [
      {
        rulePriority = 1
        description  = "Keep only the newest image"
        selection = {
          tagStatus   = "any"
          countType   = "imageCountMoreThan"
          countNumber = 1
        }
        action = {
          type = "expire"
        }
      }
    ]
  })
}
