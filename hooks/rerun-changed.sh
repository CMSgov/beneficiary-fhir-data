#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"
# Only check for files that have staged and unstaged changes
# This means they were modified by a formatter
# Lock files and READMEs generated from a directory with a tofu.tf are the exception: the hooks
# that write them rewrite a file that is usually not part of the commit, so it only shows up as an
# unstaged change
changed=()
while IFS= read -r file; do
	changed+=("$file")
done < <(git status -s | awk '/(A|M)M / || /^ M (uv\.lock|.*actions\.lock|.*\.terraform\.lock\.hcl)$/ { print $2 }')
while IFS= read -r file; do
	if [[ -f "$(dirname "$file")/tofu.tf" ]]; then
		changed+=("$file")
	fi
done < <(git status -s | awk '/^ M ops\/.*README\.md$/ { print $2 }')
if ((${#changed[@]} > 0)); then
	git add -- "${changed[@]}"
	./.git/hooks/pre-commit.prek
else
	# Force a failure here because we don't want the commit to succeed
	# if the original check failed and we don't have any changed files
	# to retry
	exit 1
fi
