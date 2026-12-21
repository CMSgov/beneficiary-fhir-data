#!/usr/bin/env bash

# Prints the start command of an ECR image as JSON with one "json" property.
# Reads repository_url, image_digest, and region from a JSON query on stdin.
# Requires jq, curl, and the AWS CLI.

set -Eeuo pipefail

query="$(cat)"
readonly query

query_field() {
	jq -er --arg key "$1" '.[$key]' <<<"$query"
}

REPOSITORY_URL="$(query_field repository_url)" || {
	echo "error: query is missing repository_url" >&2
	exit 1
}
IMAGE_DIGEST="$(query_field image_digest)" || {
	echo "error: query is missing image_digest" >&2
	exit 1
}
REGION="$(query_field region)" || {
	echo "error: query is missing region" >&2
	exit 1
}
readonly REPOSITORY_URL IMAGE_DIGEST REGION

readonly registry="${REPOSITORY_URL%%/*}"
readonly repository="${REPOSITORY_URL#*/}"

# Only the registry HTTP API serves the config blob, and it needs an ECR token as a password.
fetch_manifest() {
	local response manifest
	response="$(aws ecr batch-get-image \
		--region "$REGION" \
		--repository-name "$repository" \
		--image-ids "imageDigest=$1" \
		--output json)" || {
		echo "error: aws ecr batch-get-image failed for digest $1" >&2
		return 1
	}

	if [[ "$(jq -er '(.failures // []) | length' <<<"$response")" -gt 0 ]]; then
		jq -er '.failures[0] | "\(.failureCode): \(.failureReason // "")"' <<<"$response" >&2 ||
			echo "error: ECR could not find image digest $1" >&2
		return 1
	fi

	manifest="$(jq -er '.images[0].imageManifest | select(length > 0)' <<<"$response")" || {
		echo "error: ECR returned no image manifest for digest $1" >&2
		return 1
	}
	printf '%s\n' "$manifest"
}

manifest="$(fetch_manifest "$IMAGE_DIGEST")"

# A manifest list or OCI index names child manifests, so descend to the ARM64 manifest.
if jq -e '(.manifests? | type) == "array"' >/dev/null 2>&1 <<<"$manifest"; then
	child_digests="$(jq -er '[
    .manifests[]
    | select(.platform.architecture == "arm64" and .platform.os == "linux")
    | .digest
  ]' <<<"$manifest")"
	child_count="$(jq -er 'length' <<<"$child_digests")"
	if [[ "$child_count" -ne 1 ]]; then
		echo "error: expected one linux/arm64 manifest, found $child_count" >&2
		exit 1
	fi
	child_digest="$(jq -er '.[0]' <<<"$child_digests")"
	manifest="$(fetch_manifest "$child_digest")"
fi

config_digest="$(jq -er '.config.digest' <<<"$manifest")"

token="$(aws ecr get-login-password --region "$REGION")" || {
	echo "error: aws ecr get-login-password failed" >&2
	exit 1
}
config="$(curl --location --fail --silent --show-error \
	--user "AWS:$token" \
	"https://${registry}/v2/${repository}/blobs/${config_digest}")" || {
	echo "error: failed to download image config blob for $IMAGE_DIGEST" >&2
	exit 1
}

if [[ -z "$config" ]]; then
	echo "error: empty image config blob for $IMAGE_DIGEST" >&2
	exit 1
fi

# Docker schema 2 images write Entrypoint and Cmd, OCI images write entrypoint and cmd.
jq -c '
  (.config.Entrypoint // .config.entrypoint) as $entrypoint
  | (.config.Cmd // .config.cmd) as $cmd
  | ((($entrypoint // []) | length) > 0) as $has_entrypoint
  | ((($cmd // []) | length) > 0) as $has_cmd
  | if $has_entrypoint and $has_cmd then
      { entrypoint: $entrypoint, command: $cmd }
    elif $has_entrypoint then
      { entrypoint: $entrypoint, command: [] }
    elif $has_cmd then
      { entrypoint: [], command: $cmd }
    else
      { entrypoint: [], command: [] }
    end
  # The external data source result must be a flat map of strings, so encode
  # the entrypoint and command arrays as a JSON string under the "json" key.
  | { json: tostring }' <<<"$config"
