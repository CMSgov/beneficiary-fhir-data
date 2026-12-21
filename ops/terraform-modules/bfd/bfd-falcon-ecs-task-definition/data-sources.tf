data "aws_region" "current" {}

data "aws_ecr_repository" "app" {
  name = var.container_image_repository_name
}

data "aws_ecr_repository" "falcon" {
  name = local.falcon_image_repository_name
}

data "aws_ecr_image" "app" {
  repository_name = data.aws_ecr_repository.app.name
  image_tag       = var.container_image_tag
}

data "aws_ecr_image" "falcon" {
  repository_name = data.aws_ecr_repository.falcon.name
  image_tag       = var.falcon_image_tag
}

data "aws_ssm_parameter" "falcon_cid" {
  name            = local.falcon_cid_ssm_parameter_path
  with_decryption = false
}

data "aws_ssm_parameter" "falcon_provisioning_token" {
  name            = local.falcon_provisioning_token_ssm_parameter_path
  with_decryption = false
}

data "external" "app_image_config" {
  program = ["${path.module}/scripts/get-image-entrypoint.sh"]

  query = {
    repository_url = data.aws_ecr_repository.app.repository_url
    image_digest   = data.aws_ecr_image.app.image_digest
    region         = data.aws_region.current.region
  }
}
