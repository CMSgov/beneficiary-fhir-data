#!/usr/bin/env bash
# shellcheck disable=SC2154 # argc variables are generated externally
set -Eeuo pipefail

# @option	--type=''
# @flag 	--all
eval "$(argc --argc-eval "$0" "$@")"

SCRIPT_DIR="$(path=$(realpath "$0") && dirname "$path")"
MODEL_DIR="$(realpath "$SCRIPT_DIR/..")"
source "$MODEL_DIR/../utils/scripts/local-constants.sh"

if [[ -v argc_all ]]; then
	(
		cd "$MODEL_DIR"
		all_resources="$(uv run resources --type all)"

		echo "$all_resources" | jq -r '.[]' | while read -r name; do
			"$SCRIPT_DIR/generate-structure-map.sh" --type "$name"
		done
	)
	exit 0
fi

(
	cd "$MODEL_DIR"
	# shellcheck disable=SC2154 # argc variables are generated externally
	choice="$(uv run resources --type "$argc_type")"
	map="$(echo "$choice" | jq -r ".map")"
	resource="$(echo "$choice" | jq -r ".resource")"

	filename=$(basename -- "$map")
	map_name="${filename%.*}"

	compiled_map_path="StructureMaps/BFD-$map_name-StructureMap.json"
	java -jar validator_cli.jar compile "$resource" -version 4.0.1 -ig "$map" \
		-output "$compiled_map_path" -tx "$MATCHBOX_SERVER/tx" -ssrf-protection-enabled false

	echo "saved output to $compiled_map_path"
)
