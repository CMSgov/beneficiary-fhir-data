#!/usr/bin/env bash

# Sourced by update-tofu-docs.sh, update-tofu-locks.sh, and hooks/tofu.sh so they resolve OpenTofu
# paths and discover Terraservice roots the same way. Needs fd on the PATH for the discovery
# helpers.

# Resolves a module or Terraservice directory, relative to the current directory or absolute, to
# a directory relative to the repository root.
resolve_tofu_path() {
	local path="$1" repo_root="$2" dir
	if [[ ! -d "$path" ]] || ! dir="$(cd "$path" && pwd -P)"; then
		echo "error: not an OpenTofu module directory: $path" >&2
		return 1
	fi
	if [[ "$dir" != "$repo_root"/ops/* || ! -f "$dir/tofu.tf" ]]; then
		echo "error: not an OpenTofu module directory in ops: $path" >&2
		return 1
	fi
	printf '%s\n' "${dir#"$repo_root"/}"
}

# Returns success when the directory is a Terraservice root: ops/services/<name> or
# ops/platform/<name>.
is_terraservice_root() {
	local parent
	parent="$(dirname "$1")"
	[[ "$parent" == "ops/services" || "$parent" == "ops/platform" ]]
}

# Resolves a path and verifies that it is a Terraservice root.
resolve_terraservice_root() {
	local path="$1" repo_root="$2" root
	root="$(resolve_tofu_path "$path" "$repo_root")" || return 1
	if is_terraservice_root "$root"; then
		printf '%s\n' "$root"
		return 0
	fi
	echo "error: not a Terraservice root: $path" >&2
	return 1
}

# Prints every directory under the given paths that contains a tofu.tf file or symlink.
tofu_dirs() {
	fd -t l -t f '^tofu.tf$' "$@" -x dirname {} | sort -u
}

# Prints every Terraservice root affected by the given changed OpenTofu files. With no arguments
# it prints every root.
tofu_roots_for_files() {
	local file top family service
	{
		if (($# == 0)); then
			tofu_dirs ops/services ops/platform
		else
			for file in "$@"; do
				file="${file#./}"
				case "$file" in
				ops/services/root.tofu.tf)
					tofu_dirs ops/services
					;;
				ops/platform/root.tofu.tf)
					tofu_dirs ops/platform
					;;
				ops/providers.tf | ops/utils/scripts/update-tofu-locks.sh | ops/utils/scripts/tofu-lib.sh | hooks/tofu.sh)
					tofu_dirs ops/services ops/platform
					;;
				ops/terraform-modules/*.tf | ops/terraform-modules/*.tofu)
					tofu_dirs ops/services ops/platform
					;;
				ops/services/*/*.tf | ops/services/*/*.tofu | ops/platform/*/*.tf | ops/platform/*/*.tofu | ops/services/*/.terraform.lock.hcl | ops/platform/*/.terraform.lock.hcl)
					IFS=/ read -r top family service _ <<<"$file"
					if [[ "$top" == "ops" && ("$family" == "services" || "$family" == "platform") && -f "$top/$family/$service/tofu.tf" ]]; then
						printf '%s\n' "$top/$family/$service"
					fi
					;;
				esac
			done
		fi
	} | sort -u
}
