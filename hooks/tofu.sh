#!/usr/bin/env bash
set -euo pipefail

# Regenerates the lock files of the Terraservice roots that the given OpenTofu files belong to,
# then regenerates the OpenTofu documentation. In CI the hook only verifies the committed lock
# files and documentation, because the runner has nowhere to put a regenerated file.

if [[ "$(uname)" == "Darwin" ]] && ((BASH_VERSINFO[0] < 4)); then
	echo "hooks/tofu.sh needs bash 4 or newer on macOS, running ${BASH_VERSION}; run 'just bootstrap' and make sure Homebrew's bin directory is in your PATH" >&2
	exit 1
fi

# shellcheck source=../ops/utils/scripts/tofu-lib.sh
source "$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/ops/utils/scripts/tofu-lib.sh"

cd "$(git rev-parse --show-toplevel)"

for command in argc fd terraform-docs; do
	if ! command -v "$command" >/dev/null 2>&1; then
		echo "error: $command is required to update or verify the lock files and documentation. Run 'just bootstrap' or install it." >&2
		exit 1
	fi
done

# @arg file* Changed OpenTofu file paths
eval "$(argc --argc-eval "$0" "$@")"

roots=()
if [[ -v argc_file ]]; then
	while IFS= read -r root; do
		roots+=("$root")
	done < <(tofu_roots_for_files "${argc_file[@]}")
else
	while IFS= read -r root; do
		roots+=("$root")
	done < <(tofu_roots_for_files)
fi

if ((${#roots[@]} > 0)); then
	if [[ -n "${GITHUB_ACTIONS:-}" ]]; then
		./ops/utils/scripts/update-tofu-locks.sh --check "${roots[@]}"
	else
		./ops/utils/scripts/update-tofu-locks.sh "${roots[@]}"
		# Stage lock files that the hook created so a new Terraservice commits its lock file.
		for root in "${roots[@]}"; do
			lock_file="${root}/.terraform.lock.hcl"
			if [[ -f "$lock_file" ]] && ! git ls-files --error-unmatch -- "$lock_file" >/dev/null 2>&1; then
				git add -- "$lock_file"
			fi
		done
	fi
fi

managed_readmes() {
	local dir
	while IFS= read -r dir; do
		if [[ -f "$dir/README.md" ]]; then
			printf '%s\n' "$dir/README.md"
		fi
	done < <(tofu_dirs ops)
}

if [[ -n "${GITHUB_ACTIONS:-}" ]]; then
	./ops/utils/scripts/update-tofu-docs.sh --check
else
	declare -A readmes_before=()
	while IFS= read -r file; do
		readmes_before["$file"]="$(git hash-object -- "$file")"
	done < <(managed_readmes)
	./ops/utils/scripts/update-tofu-docs.sh
	# Stage READMEs that the generator created or changed so they commit with their module.
	while IFS= read -r file; do
		hash="$(git hash-object -- "$file")"
		if [[ "${readmes_before[$file]:-}" != "$hash" ]]; then
			git add -- "$file"
		fi
	done < <(managed_readmes)
fi
