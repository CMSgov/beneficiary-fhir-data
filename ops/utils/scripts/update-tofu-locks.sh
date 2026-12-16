#!/usr/bin/env bash

# Regenerates the .terraform.lock.hcl files of the Terraservice roots. With no arguments it
# covers every root under ops/services and ops/platform. It writes new lock files and adds
# entries for new providers while keeping locked versions. --upgrade moves every provider to
# the newest version allowed by its constraint, and --check verifies the committed lock files
# without changing them.

set -Eeuo pipefail

if [[ "$(uname)" == "Darwin" ]] && ((BASH_VERSINFO[0] < 4)); then
	echo "ops/utils/scripts/update-tofu-locks.sh needs bash 4 or newer on macOS, running ${BASH_VERSION}; run 'just bootstrap' and make sure Homebrew's bin directory is in your PATH" >&2
	exit 1
fi

REPO_ROOT="$(cd "$(git -C "$(dirname "${BASH_SOURCE[0]}")" rev-parse --show-toplevel)" && pwd -P)"
readonly REPO_ROOT
# shellcheck source=tofu-lib.sh
source "$REPO_ROOT/ops/utils/scripts/tofu-lib.sh"

# @flag --upgrade Upgrade every provider to the newest version allowed by its constraint
# @flag --check Verify lock files without changing them
# @arg path* Terraservice directory paths, relative to the current directory or absolute
eval "$(argc --argc-eval "$0" "$@")"

readonly upgrade="${argc_upgrade:-0}"
readonly check="${argc_check:-0}"
roots=()
if [[ -v argc_path ]]; then
	for path in "${argc_path[@]}"; do
		root="$(resolve_terraservice_root "$path" "$REPO_ROOT")"
		roots+=("$root")
	done
fi

cd "$REPO_ROOT"

if ((upgrade + check > 1)); then
	echo "error: --upgrade and --check cannot be used together." >&2
	exit 1
fi

expected_version="$(head -n 1 .opentofu-version)"

# Prefer the tenv-managed binary, the way `tenv_tofu` in ops/LOCAL_SETUP.md does, so a system
# tofu at a different version does not hide the one that matches .opentofu-version.
tofu_bin=""
if command -v tenv >/dev/null 2>&1; then
	tenv_bin_dir="$(tenv update-path 2>/dev/null | cut -f 1 -d ':' || true)"
	if [[ -n "$tenv_bin_dir" && -x "${tenv_bin_dir}/tofu" ]]; then
		tofu_bin="${tenv_bin_dir}/tofu"
	fi
fi
if [[ -z "$tofu_bin" ]]; then
	tofu_bin="$(command -v tofu || true)"
fi
if [[ -z "$tofu_bin" ]]; then
	echo "error: OpenTofu is not on PATH. Install OpenTofu $expected_version or add the tenv tofu binary to PATH." >&2
	echo "See ops/LOCAL_SETUP.md for the tenv helper." >&2
	exit 1
fi

actual_version="$("$tofu_bin" version | sed -n 's/^OpenTofu v//p' | head -n 1)"
if [[ "$actual_version" != "$expected_version" ]]; then
	echo "error: OpenTofu ${actual_version:-unknown} is installed, but .opentofu-version requires $expected_version." >&2
	echo "Install OpenTofu $expected_version, then rerun this command." >&2
	exit 1
fi

if ((${#roots[@]} == 0)); then
	if ! command -v fd >/dev/null 2>&1; then
		echo "error: fd is required to discover the Terraservice roots. Run 'just bootstrap' or install fd." >&2
		exit 1
	fi
	while IFS= read -r root; do
		roots+=("$root")
	done < <(tofu_dirs ops/services ops/platform)
fi

if ((${#roots[@]} == 0)); then
	echo "error: no Terraservice roots found." >&2
	exit 1
fi

# Reuse downloaded provider packages between roots. This cache is outside the repository and does
# not affect the checksums written to the lock files.
cache_dir="${XDG_CACHE_HOME:-$HOME/.cache}/opentofu/plugin-cache"
mkdir -p "$cache_dir"
cache_dir="$(cd "$cache_dir" && pwd)"
export TF_PLUGIN_CACHE_DIR="$cache_dir"

# Ignore any local CLI configuration so a filesystem or network mirror cannot produce a lock file
# with checksums for only the current platform.
temp_dir="${TMPDIR:-/tmp}"
temp_dir="${temp_dir%/}"
empty_config="$(mktemp "${temp_dir}/tofu-locks-config.XXXXXX")"
export TF_CLI_CONFIG_FILE="$empty_config"

data_dir=""
cleanup() {
	rm -rf "${data_dir:-}" "$empty_config"
}
trap cleanup EXIT

init_args=(-backend=false -input=false -no-color)
if [[ "$upgrade" == 1 ]]; then
	init_args+=(-upgrade)
fi
if [[ "$check" == 1 ]]; then
	init_args+=(-lockfile=readonly)
fi

run_init() {
	local root="$1" root_data_dir="$2"
	shift 2
	(
		cd "$root"
		TF_DATA_DIR="$root_data_dir" TF_WORKSPACE=default "$tofu_bin" init "$@"
	)
}

for root in "${roots[@]}"; do
	case "$root" in
	ops/platform/*) var_args=(-var account_type=non-prod) ;;
	ops/services/*) var_args=(-var parent_env=test) ;;
	*)
		echo "error: not a Terraservice root: $root" >&2
		exit 1
		;;
	esac

	if [[ ! -e "$root/tofu.tf" ]]; then
		echo "error: not a Terraservice root: $root" >&2
		exit 1
	fi

	if [[ "$check" == 1 ]]; then
		echo "Checking providers in $root"
	else
		echo "Locking providers in $root"
	fi

	data_dir="$(mktemp -d "${temp_dir}/tofu-locks.XXXXXX")"
	run_init "$root" "$data_dir" "${init_args[@]}" "${var_args[@]}"
	rm -rf "$data_dir"
	data_dir=""
done
