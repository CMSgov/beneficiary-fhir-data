locals {
  container_image_inputs = merge(
    {
      (var.container_name) = {
        repository_name = var.container_image_repository_name
        image_tag       = var.container_image_tag
      }
    },
    {
      for sidecar in var.sidecars : sidecar.name => {
        repository_name = sidecar.image_repository_name
        image_tag       = sidecar.image_tag
      }
    }
  )
}

data "aws_region" "current" {}

data "aws_ecr_repository" "container" {
  for_each = { for name, image in local.container_image_inputs : name => image.repository_name }
  name     = each.value
}

data "aws_ecr_repository" "falcon" {
  name = local.falcon_image_repository_name
}

data "aws_ecr_image" "container" {
  for_each        = local.container_image_inputs
  repository_name = data.aws_ecr_repository.container[each.key].name
  image_tag       = each.value.image_tag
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

data "external" "image_config" {
  for_each = local.container_image_inputs
  program  = ["${path.module}/scripts/get-image-entrypoint.sh"]

  query = {
    repository_url = data.aws_ecr_repository.container[each.key].repository_url
    image_digest   = data.aws_ecr_image.container[each.key].image_digest
    region         = data.aws_region.current.region
  }
}
