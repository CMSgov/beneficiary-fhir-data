#!/usr/bin/env bash

# Sourced by update-tofu-docs and update-tofu-locks so both resolve OpenTofu paths and discover
# directories the same way. Needs fd on the PATH for the discovery helpers.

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

# Resolves a path and verifies that it is a Terraservice root: ops/services/<name> or
# ops/platform/<name>.
resolve_terraservice_root() {
	local path="$1" repo_root="$2" root
	root="$(resolve_tofu_path "$path" "$repo_root")" || return 1
	case "$root" in
	ops/services/* | ops/platform/*)
		if [[ "${root#ops/*/}" != */* ]]; then
			printf '%s\n' "$root"
			return 0
		fi
		;;
	esac
	echo "error: not a Terraservice root: $path" >&2
	return 1
}

# Prints every directory under the given paths that contains a tofu.tf file or symlink.
tofu_dirs() {
	fd -t l -t f '^tofu.tf$' "$@" -x dirname {} | sort -u
}
