#!/usr/bin/env bash
set -Eeuo pipefail

# @describe Builds, packages, and publishes the Powertools Lambda layer for python3.15 on arm64.
#
# @option --layer-name Layer name that the data sources look up [default: bfd-platform-powertools315]
# @flag --build-only Build and pack the zip, then stop without publishing
eval "$(argc --argc-eval "$0" "$@")"

readonly layer_name="${argc_layer_name:-bfd-platform-powertools315}"
readonly build_only="${argc_build_only:-}"

build_root="$(mktemp -d)"
readonly build_root
trap 'rm -rf "$build_root"' EXIT

repo_root="$(git rev-parse --show-toplevel)"
readonly repo_root
readonly lock_file="$build_root/lock-requirements.txt"
readonly wanted_file="$build_root/resolved-packages.txt"
readonly requirements_file="$build_root/layer-requirements.txt"

if ! command -v uv >/dev/null 2>&1; then
	echo "error: uv is required. Run 'just bootstrap' to install it." >&2
	exit 1
fi

# The lock file pins every dependency version and carries the wheel hashes, so the layer matches
# the versions that the workspace resolves.
(cd "$repo_root" && uv export --frozen --no-dev --no-emit-workspace --no-emit-project) |
	sed '/ @ /d' >"$lock_file"

powertools_version="$(sed -n 's/^aws-lambda-powertools==\([^ ;]*\).*/\1/p' "$lock_file" | head -n 1)"
if [[ -z "$powertools_version" ]]; then
	echo "error: aws-lambda-powertools is not in the uv lock file" >&2
	exit 1
fi
readonly powertools_version

readonly python_version="3.15"
readonly powertools_package="aws-lambda-powertools[all]==$powertools_version"
readonly compatible_runtimes="python3.15"
readonly abi="cpython-315"
readonly uv_platform="aarch64-unknown-linux-gnu"

readonly target_dir="$build_root/python"
readonly zip_name="powertools-layer.zip"
readonly zip_path="$build_root/$zip_name"
readonly error_file="$build_root/publish-error.log"

install_package() {
	# Resolve the layer's dependencies against the lock, so every version matches the workspace.
	(
		cd "$build_root"
		uv pip install \
			--dry-run \
			--no-cache \
			--no-python-downloads \
			--only-binary :all: \
			--python-platform "$uv_platform" \
			--python-version "$python_version" \
			--target "$target_dir" \
			--constraint "$lock_file" \
			"$powertools_package"
	) 2>&1 | sed -n 's/^ + \([^=]*\)==.*/\1/p' >"$wanted_file"

	if [[ ! -s "$wanted_file" ]]; then
		echo "error: uv did not resolve $powertools_package against the lock file" >&2
		exit 1
	fi

	# Keep the resolved packages with the hashes from the lock, then require the hashes to match.
	awk 'FILENAME == ARGV[1] { wanted[$0] = 1; next }
		/^[[:space:]]*#/ { next }
		/^[^[:space:]]/ { name = $0; sub(/==.*/, "", name); keep = (name in wanted) }
		keep { print }' "$wanted_file" "$lock_file" >"$requirements_file"

	(
		cd "$build_root"
		uv pip install \
			--no-cache \
			--no-python-downloads \
			--require-hashes \
			--only-binary :all: \
			--python-platform "$uv_platform" \
			--python-version "$python_version" \
			--target "$target_dir" \
			--requirement "$requirements_file"
	)
}

check_abi() {
	# Extension modules tagged with an interpreter version must be built for python3.15. Stable ABI
	# wheels (*.abi3.so) carry no version tag, so they pass as they are.
	local so
	shopt -s nullglob globstar
	for so in "$target_dir"/**/*.so; do
		if [[ "$so" == *cpython-* && "$so" != *"$abi"* ]]; then
			echo "error: $so does not have the $abi ABI; a wheel for another interpreter was installed" >&2
			exit 1
		fi
	done
	shopt -u nullglob globstar
}

pack_layer() {
	rm -f "$zip_path"
	(
		cd "$build_root"
		zip -r -X -q "$zip_name" python
	)
}

install_package

check_abi

pack_layer

echo "Built $zip_path"
echo "SHA-256: $(sha256sum "$zip_path" | cut -d' ' -f1)"

if [[ -n "$build_only" ]]; then
	exit 0
fi

if ! command -v aws >/dev/null 2>&1; then
	echo "error: aws is required to publish the layer. Run 'just bootstrap' or install it." >&2
	exit 1
fi

publish_layer() {
	local runtimes="$1"
	local args=(
		lambda publish-layer-version
		--layer-name "$layer_name"
		--description "aws-lambda-powertools $powertools_version for python$python_version arm64"
		--zip-file "fileb://$zip_path"
		--compatible-architectures arm64
		--query LayerVersionArn
		--output text
	)
	if [[ -n "$runtimes" ]]; then
		args+=(--compatible-runtimes "$runtimes")
	fi
	aws "${args[@]}"
}

echo "Publishing layer $layer_name"
if ! arn="$(publish_layer "$compatible_runtimes" 2>"$error_file")"; then
	if grep -qE 'InvalidParameterValue|ValidationException' "$error_file"; then
		echo "warning: the region rejected --compatible-runtimes '$compatible_runtimes'; publishing without runtime metadata" >&2
		arn="$(publish_layer "")"
	else
		echo "error: publishing the layer failed:" >&2
		cat "$error_file" >&2
		exit 1
	fi
fi

echo "Published $arn"
