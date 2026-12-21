#!/usr/bin/env bash

# Regenerates the terraform-docs blocks of the OpenTofu modules and Terraservices. With no
# arguments it covers every directory that has a tofu.tf. Each Terraservice root's lock file pins
# the versions in links for providers with lock entries, and --check reports stale documentation
# without writing.

set -Eeuo pipefail

if [[ "$(uname)" == "Darwin" ]] && ((BASH_VERSINFO[0] < 4)); then
	echo "ops/utils/scripts/update-tofu-docs.sh needs bash 4 or newer on macOS, running ${BASH_VERSION}; run 'just bootstrap' and make sure Homebrew's bin directory is in your PATH" >&2
	exit 1
fi

REPO_ROOT="$(cd "$(git -C "$(dirname "${BASH_SOURCE[0]}")" rev-parse --show-toplevel)" && pwd -P)"
readonly REPO_ROOT
# shellcheck source=tofu-lib.sh
source "$REPO_ROOT/ops/utils/scripts/tofu-lib.sh"

# @flag --check Report directories whose documentation is out of date, without changing files
# @arg path* OpenTofu module or Terraservice paths, relative to the current directory or absolute
eval "$(argc --argc-eval "$0" "$@")"

readonly check="${argc_check:-0}"
dirs=()
if [[ -v argc_path ]]; then
	for path in "${argc_path[@]}"; do
		dir="$(resolve_tofu_path "$path" "$REPO_ROOT")"
		dirs+=("$dir")
	done
fi

cd "$REPO_ROOT"

config="$REPO_ROOT/.terraform-docs.yml"
temp_dir="${TMPDIR:-/tmp}"
temp_dir="${temp_dir%/}"

if ! command -v terraform-docs >/dev/null; then
	echo "error: terraform-docs is required to update the OpenTofu documentation. Run 'just bootstrap' or install it." >&2
	exit 1
fi

if ((${#dirs[@]} == 0)); then
	if ! command -v fd >/dev/null; then
		echo "error: fd is required to discover the OpenTofu modules. Run 'just bootstrap' or install it." >&2
		exit 1
	fi
	while IFS= read -r dir; do
		dirs+=("$dir")
	done < <(tofu_dirs ops)
fi

# terraform-docs turns range constraints into `latest` provider links. For a Terraservice root
# with a lock file, rewrite the links for providers in that file to their locked versions so the
# documentation points at the version the Terraservice installs. Shared modules and providers
# without a lock entry keep the `latest` links.
pin_locked_providers() {
	local readme="$1" lock_file="$2" provider version tmp_file
	local -a sed_args=()

	[[ -f "$lock_file" ]] || return 0

	# BSD awk cannot parse a slash inside a bracket expression in a regex literal, so strip the
	# registry host with string functions instead.
	while read -r provider version; do
		sed_args+=(-e "s#(providers/${provider})/latest/docs#\\1/${version}/docs#g")
	done < <(
		awk '
			/^provider / {
				name = $2
				gsub(/"/, "", name)
				slash = index(name, "/")
				if (slash > 0) name = substr(name, slash + 1)
				provider = name
			}
			/^  version[[:space:]]+=/ {
				version = $3
				gsub(/"/, "", version)
				if (provider != "") print provider, version
			}
		' "$lock_file"
	)

	if ((${#sed_args[@]} > 0)); then
		tmp_file="$(mktemp "${temp_dir}/tofu-docs.XXXXXX")"
		sed -E "${sed_args[@]}" "$readme" >"$tmp_file"
		cat "$tmp_file" >"$readme"
		rm -f "$tmp_file"
	fi
}

# terraform-docs creates new README files without a trailing newline, which the end-of-file fixer
# would reject on the next commit.
ensure_trailing_newline() {
	local readme="$1"
	if [[ -s "$readme" && -n "$(tail -c 1 "$readme")" ]]; then
		printf '\n' >>"$readme"
	fi
}

# Renders one directory's documentation in a scratch directory so --check can compare it without
# touching the working tree. The module root files are copied, including the symlinked tofu.tf
# and the lock file that pins the provider versions for Terraservice roots.
render_docs() {
	local dir="$1" render_dir="$2" file
	local -a terraform_docs_args=()
	local terraservice_root=0
	for file in "$dir"/*.tf "$dir"/*.tofu "$dir"/README.md; do
		if [[ -f "$file" ]]; then
			cp -L "$file" "$render_dir/"
		fi
	done
	if is_terraservice_root "$dir"; then
		terraservice_root=1
		if [[ -f "$dir/.terraform.lock.hcl" ]]; then
			cp -L "$dir/.terraform.lock.hcl" "$render_dir/"
		fi
	else
		terraform_docs_args+=(--lockfile=false)
	fi
	terraform-docs --config "$config" "${terraform_docs_args[@]}" "$render_dir" >"$render_dir/terraform-docs.log" 2>&1 || {
		cat "$render_dir/terraform-docs.log" >&2
		return 1
	}
	rm -f "$render_dir/terraform-docs.log"
	if [[ "$terraservice_root" == "1" ]]; then
		pin_locked_providers "$render_dir/README.md" "$dir/.terraform.lock.hcl"
	fi
	ensure_trailing_newline "$render_dir/README.md"
}

update_dir_docs() {
	local dir="$1"
	if is_terraservice_root "$dir"; then
		terraform-docs --config "$config" "$dir"
		pin_locked_providers "$dir/README.md" "$dir/.terraform.lock.hcl"
	else
		terraform-docs --config "$config" --lockfile=false "$dir"
	fi
	ensure_trailing_newline "$dir/README.md"
}

scratch_dir=""
cleanup() {
	rm -rf "${scratch_dir:-}"
}
trap cleanup EXIT

status=0
for dir in "${dirs[@]}"; do
	if [[ "$check" == 1 ]]; then
		scratch_dir="$(mktemp -d "${temp_dir}/tofu-docs.XXXXXX")"
		render_docs "$dir" "$scratch_dir"
		if ! diff -u "$dir/README.md" "$scratch_dir/README.md"; then
			echo "error: $dir/README.md is out of date. Run 'just tofu-docs ${dir}'." >&2
			status=1
		fi
		rm -rf "$scratch_dir"
		scratch_dir=""
	else
		update_dir_docs "$dir"
	fi
done

exit "$status"
