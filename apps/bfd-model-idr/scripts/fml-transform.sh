#!/usr/bin/env bash
# shellcheck disable=SC2154 # argc variables are generated externally
set -Eeuo pipefail

# @option --clm-uniq-id
# @flag   --generate
# @option --patients=5
# @option --input
# @option --output
# @option --profile-type[=CMS|Basis|Regular]
eval "$(argc --argc-eval "$0" "$@")"

# resolve paths before changing directory so relative paths work
if [[ -n ${argc_input:-} ]]; then
	argc_input=$(realpath "$argc_input")
fi
mkdir -p "$argc_output"
argc_output=$(realpath "$argc_output")

script=$(realpath "$0")
cd "$(dirname "$script")/.."

if [[ -n ${argc_generate:-} ]]; then
	# test_samples2 is read recursively by integration test base, so the server loads this data, fun!
	data=$(realpath ../bfd-pipeline-idr/test_samples2)/fml-parity
	rm -rf "$data" "$argc_output"
	mkdir -p "$data" "$argc_output"

	# do a fresh generation
	just patient-generator --patients "$argc_patients" --claims --out-dir "$data"

	# run this script again for each claim. the server only returns the latest version of a claim
	for id in $(yq -p csv -oy --csv-auto-parse=false '.[] | select(.CLM_LTST_CLM_IND == "Y") | .CLM_UNIQ_ID' "$data/SYNTHETIC_CLM.csv"); do
		"$script" --clm-uniq-id="$id" --input "$data" --output "$argc_output" --profile-type "$argc_profile_type" ||
			echo "FML transform failed for claim $id"
	done

	# we're doing a full rerun of patient-generator, and this causes key collisions (I think there should only ever be
	# the one in the main test_samples2 folder, when the integration tests run it gets sad if its in fml-parity)
	rm -f "$data/SYNTHETIC_CLM_ANSI_SGNTR.csv"

	exit 0
fi

if [[ -z ${argc_clm_uniq_id:-} || -z ${argc_input:-} ]]; then
	echo "either --generate or both --clm-uniq-id and --input are required" >&2
	exit 1
fi

id=$argc_clm_uniq_id
input=$argc_input
output=$argc_output/$id

rm -rf "$output"
mkdir -p "$output"

uv run generate-sample eob --clm-uniq-id "$id" --source-directory "$input" --output-directory "$output"

# generate-sample names the file after the claim type and the output dir only ever holds this one sample
sample=$(find "$output" -maxdepth 1 -name 'eob-*.json' | head -1)

# part D uses the pharmacy map, all other claim types share EOB-Base.map and we just use inpatient-nch because its first
if [[ $(jq -r .resourceType "$sample") == ExplanationOfBenefit-Pharmacy ]]; then
	resource="EOB - Pharmacy"
else
	resource="EOB - Base (Inpatient-NCH)"
fi

./scripts/fhir-transform.sh \
	--resource "$resource" \
	--profile-type "$argc_profile_type" \
	--input "$sample" \
	--output "$output/fml-eob.json"
