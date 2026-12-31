#!/usr/bin/env bash
# shellcheck disable=SC2154 # argc variables are generated externally
set -Eeuo pipefail

# @option	--resource=''
# @flag		--all
eval "$(argc --argc-eval "$0" "$@")"

SCRIPT_DIR="$(path=$(realpath "$0") && dirname "$path")"
MODEL_DIR="$(realpath "$SCRIPT_DIR/..")"
source "$MODEL_DIR/../utils/scripts/local-constants.sh"

if [[ -v argc_all ]]; then
	(
		cd "$MODEL_DIR"
		all_resources="$(uv run resources --resource all)"
		echo "$all_resources" | jq -r '.[].name' | while read -r name; do
			"$SCRIPT_DIR/conformance-test.sh" --resource "$name" || true
		done
	)

	exit 0
fi

(
	cd "$MODEL_DIR"
	# shellcheck disable=SC2154 # argc variables are generated externally
	choice="$(uv run resources --resource "$argc_resource")"
	output="$(echo "$choice" | jq -r ".output")"
	uv run conformance-validator "$output"
)
