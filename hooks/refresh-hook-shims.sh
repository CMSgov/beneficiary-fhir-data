#!/usr/bin/env bash
set -euo pipefail

# Git hook shims are copies made by `just bootstrap`, so they drift from the tracked scripts in
# hooks/ whenever those change. Refresh them here so a change takes effect without everyone
# re-running bootstrap: the wrapper invokes the rerun script by path, so the refreshed copy is
# used by the retry within the same commit.
cd "$(git rev-parse --show-toplevel)"
hooks_dir="$(git rev-parse --git-path hooks)"

# A repo that only ran `prek install` has no wrapper to refresh, so build the pair first.
if [[ ! -f "${hooks_dir}/pre-commit.prek" ]]; then
	prek install --hook-type pre-commit --force
	if prek_cmd="$(git config --get hook.prek-managed-pre-commit.command)"; then
		# On Git 2.54+, prek 0.6.1 registers hooks in .git/config instead of writing
		# .git/hooks/pre-commit. As a workaround, we copy the command into pre-commit.prek
		# for our wrapper to invoke then unset the .git/config hook so Git doesn't run it directly
		# before our wrapper otherwise any formatting changes would fail and abort a commit
		# before our wrapper retries
		printf '#!/usr/bin/env bash\n%s\n' "$prek_cmd" >"${hooks_dir}/pre-commit.prek"
		chmod +x "${hooks_dir}/pre-commit.prek"
		git config --unset-all hook.prek-managed-pre-commit.event
		git config --unset-all hook.prek-managed-pre-commit.command
		git config --fixed-value --unset-all prek.managedHook pre-commit
	elif [[ -f "${hooks_dir}/pre-commit" ]]; then
		mv "${hooks_dir}/pre-commit" "${hooks_dir}/pre-commit.prek"
	fi
fi

for pair in "pre-commit run-pre-commit.sh" "pre-commit.rerun rerun-changed.sh"; do
	dest="${hooks_dir}/${pair%% *}"
	src="hooks/${pair#* }"
	if cmp -s "$src" "$dest"; then
		continue
	fi
	# Rename rather than copy so a shim that is mid-execution is not truncated
	tmp="$(mktemp)"
	cp -p "$src" "$tmp"
	mv "$tmp" "$dest"
done

# We previously had a pre-push hook
# Ensure it's removed to prevent any conflicts with the current checks
rm -f "${hooks_dir}/pre-push"

if [[ ! -f "${hooks_dir}/post-checkout" ]]; then
	prek install --hook-type post-checkout
fi

if [[ ! -f "${hooks_dir}/post-merge" ]]; then
	prek install --hook-type post-merge
fi
