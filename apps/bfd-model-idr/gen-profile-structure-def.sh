#!/usr/bin/env bash

set -Eeuo pipefail

SCRIPT_DIR="$(path=$(realpath "$0") && dirname "$path")"
VERSION="2.2.0"
RESOURCE_TYPE="ExplanationOfBenefit"
DELETE_TMP_FILES=true
TYPE=""
TMP_DIRS=()

# Map of --type value -> generator function name.
# Add new profile types here as you add generate_<type> functions.
declare -A GENERATORS=(
	[pharmacy]=generate_pharmacy
	[inpatient]=generate_inpatient
	[outpatient]=generate_outpatient
	[outpatient - non - clinician]=generate_outpatient_non_clinician
)

usage() {
	local valid_types
	valid_types="$(
		IFS=,
		echo "${!GENERATORS[*]}"
	)"
	echo "Usage: $0 [--delete-tmp-files] [--type <${valid_types}>]" >&2
}

cleanup_tmp_dirs() {
	if [[ "$DELETE_TMP_FILES" == true ]]; then
		local dir
		for dir in "${TMP_DIRS[@]}"; do
			echo "Removing tmp dir: $dir"
			rm -rf -- "$dir"
		done
	fi
}
trap cleanup_tmp_dirs EXIT

while [[ $# -gt 0 ]]; do
	case "$1" in
	--keep-tmp-files)
		DELETE_TMP_FILES=false
		shift
		;;
	--type)
		if [[ $# -lt 2 ]]; then
			echo "Error: --type requires a value" >&2
			usage
			exit 1
		fi
		TYPE="$2"
		shift 2
		;;
	-h | --help)
		usage
		exit 0
		;;
	*)
		echo "Unknown option: $1" >&2
		usage
		exit 1
		;;
	esac
done

if [[ -n "$TYPE" && -z "${GENERATORS[$TYPE]+x}" ]]; then
	echo "Error: unknown type '$TYPE'" >&2
	usage
	exit 1
fi

download_structure_definition() {
	local narrative_url="$1"
	local output_path="$2"

	if [[ -z "$narrative_url" || -z "$output_path" ]]; then
		echo "Usage: download_structure_definition <narrative_url> <output_path>" >&2
		return 1
	fi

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
		-tx n/a -ig "$input_sd_path" -output "$output_path"

	local rc=$?
	if [ "$rc" -ne 0 ]; then
		echo "Snapshot generation failed (exit $rc)" >&2
		return 1
	fi

	echo "Snapshot written to: $output_path"
}

run_generator() {
	local tmp_dir
	tmp_dir=$(mktemp -d "$SCRIPT_DIR"/structure-definition/generation/data.XXXXXX)
	TMP_DIRS+=("$tmp_dir")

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

	uv run gen-structure-def --source-yaml "$SCRIPT_DIR/dictionary-support-files/$yaml" \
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
		"${source_args[@]}" >/dev/tty 2>&1

	if ! generate_snapshot "$ig_file" "$diff_file" "$target_file"; then
		echo "Could not generate snapshot; aborting." >&2
		exit 1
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
		sources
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
		sources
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
		sources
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
		sources
}

just install-fhir-validator

if [[ -n "$TYPE" ]]; then
	"${GENERATORS[$TYPE]}"
else
	for t in "${!GENERATORS[@]}"; do
		echo "=== Generating: $t ==="
		"${GENERATORS[$t]}"
	done
fi
