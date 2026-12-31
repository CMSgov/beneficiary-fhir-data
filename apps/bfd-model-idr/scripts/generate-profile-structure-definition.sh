#!/usr/bin/env bash

set -Eeuo pipefail

# @option	--type=''
# @flag 	--keep-tmp-files
eval "$(argc --argc-eval "$0" "$@")"

SCRIPT_DIR="$(path=$(realpath "$0") && dirname "$(dirname "$path")")"
VERSION="2.2.0"
RESOURCE_TYPE="ExplanationOfBenefit"
DELETE_TMP_FILES=true
[[ -n "${argc_keep_tmp_files:-}" ]] && DELETE_TMP_FILES=false
TYPE="${argc_type:-}"
GEN_TMP_BASE="$SCRIPT_DIR/structure-definition/generation"

# Map of --type value -> generator function name.
# Add new profile types here as you add generate_<type> functions.
declare -A GENERATORS=(
	[pharmacy]=generate_pharmacy
	[inpatient]=generate_inpatient
	[outpatient]=generate_outpatient
	["outpatient-non-clinician"]=generate_outpatient_non_clinician
)

cleanup_tmp_dirs() {
	if [[ "$DELETE_TMP_FILES" == true && -d "$GEN_TMP_BASE" ]]; then
		echo "Removing tmp dir: $GEN_TMP_BASE"
		rm -rf "$GEN_TMP_BASE"
	fi
}
trap cleanup_tmp_dirs EXIT

download_structure_definition() {
	local narrative_url="$1"
	local output_path="$2"

	local json_url="${narrative_url/\/en\//\/}.json"

	if ! curl -fsSL -H "Accept: application/fhir+json" -o "$output_path" "$json_url"; then
		echo "Error: failed to download $json_url" >&2
		return 1
	fi

	echo "Downloaded: $json_url -> $output_path"
}

generate_snapshot() {
	local input_sd_path="$1"
	local differential_path="$2"
	local output_path="$3"

	local validator_jar_path
	validator_jar_path="$(git rev-parse --show-toplevel)/apps/bfd-model-idr/validator_cli.jar"

	echo "Running: java -jar $validator_jar_path snapshot $differential_path -tx n/a -ig $input_sd_path -output $output_path"

	java -jar "$validator_jar_path" snapshot "$differential_path" \
		-tx "$MATCHBOX_SERVER/tx" -ig "$input_sd_path" -ig "$SCRIPT_DIR/sushi/fsh-generated/resources" -output "$output_path" -ssrf-protection-enabled false

	echo "Snapshot written to: $output_path"
}

run_generator() {
	mkdir -p "$GEN_TMP_BASE"
	local tmp_dir
	tmp_dir=$(mktemp -d "$GEN_TMP_BASE/data.XXXXXX")

	echo "Run directory: $tmp_dir"

	local ig="$1"
	local profile="$2"
	local yaml="$3"
	local name="$4"
	local title="$5"
	local description="$6"
	local output_file="$7"
	local url="$8"
	local -n applies_to="$9"
	local -n source="${10}"
	local id="${11}"

	local ig_file="$tmp_dir/ig.json"
	local diff_file="$tmp_dir/diff.json"
	local target_file="$SCRIPT_DIR/structure-definition/$output_file"

	download_structure_definition "$ig" "$ig_file"

	local applies_to_args=()
	for item in "${applies_to[@]}"; do
		applies_to_args+=(--applies-to "$item")
	done

	local source_args=()
	for item in "${source[@]}"; do
		source_args+=(--sources "$item")
	done

	uv run generate-structure-definition --source-yaml "$SCRIPT_DIR/dictionary-support-files/$yaml" \
		--ig-file "$ig_file" \
		--differential-file "$diff_file" \
		--profile "$profile" \
		--name "$name" \
		--title "$title" \
		--description "$description" \
		--version "$VERSION" \
		--resource-type "$RESOURCE_TYPE" \
		--url "$url" \
		"${applies_to_args[@]}" \
		"${source_args[@]}" \
		--id "$id"

	if ! generate_snapshot "$ig_file" "$diff_file" "$target_file"; then
		echo "Could not generate snapshot; aborting." >&2
		exit 1
	else
		local diff_file_name="$SCRIPT_DIR/structure-definition/${output_file%.json}-Differential.json"
		echo "Copying differential to $diff_file_name"
		cp "$diff_file" "$diff_file_name"
	fi
}

generate_pharmacy() {
	# shellcheck disable=SC2034
	local applies=("Pharmacy")
	# shellcheck disable=SC2034
	local sources=("DDPS")
	run_generator "https://hl7.org/fhir/us/carin-bb/STU2.2/en/StructureDefinition-C4BB-ExplanationOfBenefit-Pharmacy" \
		"CMS" \
		"ExplanationOfBenefit-Pharmacy.yaml" \
		"ExplanationOfBenefit-Pharmacy-CMS" \
		"ExplanationOfBenefit Pharmacy CMS" \
		"This is the CMS Pharmacy Profile." \
		"CMS-ExplanationOfBenefit-Pharmacy.json" \
		"https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Pharmacy" \
		applies \
		sources \
		"cms-eob-pharmacy"
}

generate_inpatient() {
	# shellcheck disable=SC2034
	local applies=("Inpatient")
	# shellcheck disable=SC2034
	local sources=("NCH" "FISS")
	run_generator "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Inpatient-Institutional" \
		"CMS" \
		"ExplanationOfBenefit.yaml" \
		"ExplanationOfBenefit-Inpatient-CMS" \
		"ExplanationOfBenefit Inpatient Institutional CMS" \
		"This is the CMS Inpatient Institutional Profile." \
		"CMS-ExplanationOfBenefit-Inpatient-Institutional.json" \
		"https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Inpatient-Institutional" \
		applies \
		sources \
		"cms-eob-inpatient-institutional"
}

generate_outpatient() {
	# shellcheck disable=SC2034
	local applies=("Outpatient")
	# shellcheck disable=SC2034
	local sources=("NCH" "FISS")
	run_generator "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Outpatient-Institutional" \
		"CMS" \
		"ExplanationOfBenefit.yaml" \
		"ExplanationOfBenefit-Outpatient-CMS" \
		"ExplanationOfBenefit Outpatient Institutional CMS" \
		"This is the CMS Outpatient Institutional Profile." \
		"CMS-ExplanationOfBenefit-Outpatient-Institutional.json" \
		"https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Outpatient-Institutional" \
		applies \
		sources \
		"cms-eob-outpatient-institutional"
}

generate_outpatient_non_clinician() {
	# shellcheck disable=SC2034
	local applies=("Carrier" "DME")
	# shellcheck disable=SC2034
	local sources=("NCH" "MCS" "VMS")
	run_generator "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Professional-NonClinician" \
		"CMS" \
		"ExplanationOfBenefit.yaml" \
		"ExplanationOfBenefit-Professional-NonClinician-CMS" \
		"ExplanationOfBenefit Professional Non Clinician Institutional CMS" \
		"This is the CMS Professional Non Clinician Institutional Profile." \
		"CMS-ExplanationOfBenefit-Professional-NonClinician.json" \
		"https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Professional-NonClinician" \
		applies \
		sources \
		"cms-eob-professional-non-clinician"
}

if [[ -n "$TYPE" ]]; then
	"${GENERATORS[$TYPE]}"
else
	for t in "${!GENERATORS[@]}"; do
		echo "=== Generating: $t ==="
		"${GENERATORS[$t]}"
	done
fi
