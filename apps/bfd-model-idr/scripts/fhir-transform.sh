#!/usr/bin/env bash
# shellcheck disable=SC2154 # argc variables are generated externally
set -Eeuo pipefail

# @option	--resource=''
# @option	--profile-type[=CMS|Basis|Regular]
# @option	--input
# @option	--output
# @flag 	--all
eval "$(argc --argc-eval "$0" "$@")"

SCRIPT_DIR="$(path=$(realpath "$0") && dirname "$path")"
MODEL_DIR="$(realpath "$SCRIPT_DIR/..")"
source "$MODEL_DIR/../utils/scripts/local-constants.sh"

if [[ -v argc_all ]]; then
	(
		cd "$MODEL_DIR"
		all_resources="$(uv run resources --resource all)"
		echo "$all_resources" | jq -r '.[].name' | while read -r name; do
			# shellcheck disable=SC2154 # argc variables are generated externally
			"$SCRIPT_DIR/fhir-transform.sh" --resource "$name" --profile-type "$argc_profile_type"
		done
	)
	exit 0
fi

(
	cd "$MODEL_DIR"
	# shellcheck disable=SC2154
	choice="$(uv run resources --resource "$argc_resource")"

	map="$(echo "$choice" | jq -r ".map")"
	resource="$(echo "$choice" | jq -r ".resource")"
	input="${argc_input:-$(echo "$choice" | jq -r ".sample")}"
	output="${argc_output:-$(echo "$choice" | jq -r ".output")}"
	type="$(echo "$choice" | jq -r ".type")"

	filename=$(basename -- "$map")
	map_name="${filename%.*}"

	input_file="$input"

	if [[ "$type" == "EOB" || "$type" == "EOB Pharmacy" ]]; then
		echo "augmenting input file"
		filename=$(basename -- "$input")
		out_name="${filename%.*}"
		uv run augment-sample-resources "$input" "$argc_profile_type"
		input_file="out/${out_name}_temp.json"
	fi

	compiled_map_path="StructureMaps/BFD-$map_name-StructureMap.json"
	sushi_resources=$(find ./sushi/fsh-generated/resources/*.json -print0 | xargs -0 -I {} echo " -ig {}" | tr -d '\n')
	# shellcheck disable=SC2046 # We want word splitting here
	java -jar validator_cli.jar transform "$resource" "$input_file" -output "$output" \
		-version 4.0.1 -ig "$compiled_map_path" -ig hl7.fhir.us.carin-bb#2.2.0 $(uv run map-imports "$compiled_map_path") \
		$sushi_resources -tx "$MATCHBOX_SERVER/tx" -ssrf-protection-enabled false

)
