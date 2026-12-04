#!/usr/bin/env bash
# shellcheck disable=SC2154 # argc variables are generated externally
set -Eeuo pipefail

# @option --clm-uniq-id
# @flag   --generate
# @option --patients=5
# @option --input
# @option --output!
# @option --profile-type[=CMS|Basis|Regular]
eval "$(argc --argc-eval "$0" "$@")"

script=$(realpath "$0")
cd "$(dirname "$script")"

if [[ -n ${argc_generate:-} ]]; then
	# test_samples2 is read recursively by the integration tests, so the server loads this data too
	data=$(realpath ../bfd-pipeline-idr/test_samples2)/fml-parity

	# the generator always writes to out/, so copy the result over
	rm -f out/SYNTHETIC_*.csv
	uv run bfd-synthetic-generator/patient_generator.py --patients "$argc_patients" --claims
	rm -rf "$data" "$argc_output"
	mkdir -p "$data" "$argc_output"
	cp out/SYNTHETIC_*.csv "$data"
	rm "$data/SYNTHETIC_CLM_ANSI_SGNTR.csv"

	# run this script again for each claim. the server only returns the latest version of a claim
	for id in $(yq -p csv -oy --csv-auto-parse=false '.[] | select(.CLM_LTST_CLM_IND == "Y") | .CLM_UNIQ_ID' "$data/SYNTHETIC_CLM.csv"); do
		"$script" --clm-uniq-id="$id" --input "$data" --output "$argc_output" --profile-type "$argc_profile_type" ||
			echo "FML transform failed for claim $id"
	done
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

uv run generate-eob-sample --clm-uniq-id "$id" --source-directory "$input" --output-directory "$output"

# generate-eob-sample names the file after the claim type (eob-outpatient-nch.json, eob-pharmacy.json, ...),
# and the output dir only ever holds this one sample
sample=$(find "$output" -maxdepth 1 -name 'eob-*.json' | head -1)

# the generator sets resourceType to ExplanationOfBenefit-Pharmacy for part D claims.
# every other claim type uses ExplanationOfBenefit-Base.map, so any of the non-pharmacy EOB
# entries in resources.py works. Inpatient-NCH is just the one we pick. --input and --output
# replace the entry's sample and output paths, so only its map is used.
if [[ $(jq -r .resourceType "$sample") == ExplanationOfBenefit-Pharmacy ]]; then
	resource="EOB - Pharmacy"
else
	resource="EOB - Base (Inpatient-NCH)"
fi

./fhir-transform.sh \
	--resource "$resource" \
	--profile-type "$argc_profile_type" \
	--input "$sample" \
	--output "$output/fml-eob.json"
