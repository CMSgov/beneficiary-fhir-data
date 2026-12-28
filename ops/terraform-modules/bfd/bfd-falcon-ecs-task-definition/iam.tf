locals {
  execution_role_name = element(
    split("/", var.execution_role_arn),
    length(split("/", var.execution_role_arn)) - 1
  )
}

data "aws_iam_policy_document" "falcon" {
  statement {
    sid = "AllowPullFalconImageFromECR"
    actions = [
      "ecr:BatchCheckLayerAvailability",
      "ecr:GetDownloadUrlForLayer",
      "ecr:BatchGetImage",
    ]
    resources = [data.aws_ecr_repository.falcon.arn]
  }

  statement {
    sid = "AllowGetFalconSsmParameters"
    actions = [
      "ssm:GetParameter",
      "ssm:GetParameters",
    ]
    resources = [
      data.aws_ssm_parameter.falcon_cid.arn,
      data.aws_ssm_parameter.falcon_provisioning_token.arn,
    ]
  }

  statement {
    sid       = "AllowDecryptFalconSsmParameters"
    actions   = ["kms:Decrypt"]
    resources = [var.platform_kms_key_arn]

    condition {
      test     = "StringEquals"
      variable = "kms:ViaService"
      values   = ["ssm.${data.aws_region.current.region}.amazonaws.com"]
    }

    condition {
      test     = "StringEquals"
      variable = "kms:EncryptionContext:PARAMETER_ARN"
      values = [
        data.aws_ssm_parameter.falcon_cid.arn,
        data.aws_ssm_parameter.falcon_provisioning_token.arn,
      ]
    }
  }
}

resource "aws_iam_policy" "falcon" {
  name_prefix = "${var.task_family}-falcon-policy-"
  path        = var.iam_path
  description = "Grants the ${var.task_family} Execution Role Falcon image and SSM access"
  policy      = data.aws_iam_policy_document.falcon.json
}

resource "aws_iam_role_policy_attachment" "falcon" {
  role       = local.execution_role_name
  policy_arn = aws_iam_policy.falcon.arn
}
