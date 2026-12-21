env_pattern := "(\\d+-)?(test|sandbox|prod)"
env_local_pattern := f"({{ env_pattern }}|local)"
env_help := "BFD environment"

default:
    just --list

[doc("""Installs development dependencies in your local machine.
Should be ran once for new devs or when dependencies change""")]
[group("setup")]
bootstrap: && setup-vscode
    #!/usr/bin/env bash
    set -Eeuo pipefail

    ./hooks/install-java-format.sh
    ./hooks/install-fhir-validator.sh
    # Install dependencies used in our scripts
    brew install uv yq taplo prek tenv argc bash coreutils fd jq nvm terraform-docs shfmt gh findutils
    # The extension used by the prek hook that checks the Actions lockfile.
    # Installing an extension that is already present is a no-op.
    gh extension install github/gh-actions-lock
    # Some people may not have installed VS Code from brew,
    # so skip if it already exists
    if !command -v code >/dev/null 2>&1
    then
        brew install --cask visual-studio-code
    fi
    # Install prek and overwrite the default prek hook with our own shims and wrapper around it
    # that will automatically re-add any formatting and specific lockfile changes before
    # committing. This is not possible out of the box at the time of writing this
    # See https://github.com/j178/prek/issues/1051
    ./hooks/refresh-hook-shims.sh

[doc("Sets up recommended VS Code settings and extensions")]
[group("setup")]
setup-vscode:
    uv run hooks/merge_vscode_settings.py
    ./hooks/install-recommended-extensions.sh

[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("""Extracts the certificate from the server.
Useful when new clients connect to BFD and need the cert for host verification.""")]
[group('utilities')]
extract-server-cert env:
    curl -k -w "%{certs}" "https://{{ env }}.fhirv3.bfd.cmscloud.local"

[arg("query", help="Querystring to send with the request")]
[arg("samhsa", long, value="1", help="When set, uses a certificate that is allowed to see samhsa data")]
[arg("env", long, pattern=env_pattern, help=env_help)]
[arg("resource", pattern="(Patient|Coverage|ExplanationOfBenefit)", help="FHIR resource")]
[doc("Sends a request to BFD")]
[group('server')]
bfd-request resource query env samhsa="":
    BFD_ENV="{{ env }}" ./apps/utils/scripts/bfd-request.sh "{{ resource }}" "{{ query }}" \
        {{ if samhsa == "1" { "--samhsa" } else { "" } }}

[doc("Rebuilds the entire maven project. This needs to be ran after a release.")]
[group('server')]
java-build-all:
    cd ./apps && mvn clean install -DskipITs -DskipTests --threads=1C

[arg("tag", long, help="Tag the image, and any base images built, with this version")]
[arg("platform", long, help="Target platform, overriding the one in the build matrix")]
[arg("no_base", long="no-base", value="1", help="Do not build the base images this image needs")]
[arg("dry_run", long="dry-run", value="1", help="Print the podman command for each image in the chain and stop")]
[doc("""Builds one of the repository's container images locally with podman.
The image name is one of the names printed by `just docker-images`. A tag pins derived images to the
base images built in the same run, so `just docker-build bfd-platform-idr-pipeline --tag 2.999.0`
builds and tags `bfd-platform-base-python:2.999.0` first.""")]
[group('docker')]
docker-build image tag="" platform="" no_base="" dry_run="":
    ./ops/utils/scripts/build-image.sh "{{ image }}" \
        {{ if tag != "" { "--tag " + tag } else { "" } }} \
        {{ if platform != "" { "--platform " + platform } else { "" } }} \
        {{ if no_base == "1" { "--no-base" } else { "" } }} \
        {{ if dry_run == "1" { "--dry-run" } else { "" } }}

[doc("Lists the images that `just docker-build` can build")]
[group('docker')]
docker-images:
    ./ops/utils/scripts/build-image.sh --list

[doc("Helper command to remove all containers")]
[group('docker')]
remove-all-containers:
    docker stop $(docker ps -aq) && docker rm $(docker ps -aq)

[arg("no_baseline", long="no-baseline", value="1", help="Run basedpyright with the baseline disabled, listing the findings it normally suppresses")]
[doc("""Runs every check a Python change must pass: lockfile consistency, lint, formatting and type
checking. Works from any directory and always checks the workspace root. The same checks, plus the
workspace member test suites, run as prek hooks on each commit. The `--no-baseline` run reports
failure by design, since the baselined findings are then visible errors.""")]
[group('python')]
py-check no_baseline="":
    ./ops/utils/scripts/py-check.sh {{ if no_baseline == "1" { "--no-baseline" } else { "" } }}

[arg("member", long, help="Run one member's tests, by project name (e.g. idr-pipeline) or directory (e.g. apps/bfd-pipeline-idr, relative to the current directory)")]
[arg("list", long, value="1", help="List the names of workspace members that have tests")]
[doc("""Runs the pytest suites of workspace members. With no arguments, the suite of every member
that has tests runs. `--member` runs just one, given by project name or directory, and `--list`
prints the member names that have tests.""")]
[group('python')]
[no-cd]
py-test list="" member="":
    {{ justfile_directory() }}/ops/utils/scripts/py-test.sh {{ if list == "1" { "--list" } else { "" } }} \
        {{ if member != "" { f"--member \"{{ member }}\"" } else { "" } }}

[arg("yes", long, value="1", help="Delete every stale environment without asking")]
[arg("dry_run", long="dry-run", value="1", help="List the environments and their sizes without deleting anything")]
[doc("""Deletes the per-project virtual environments left over from before the repository became a uv
workspace, asking before each one. Those environments are inert now that every Python command runs
from the workspace root, though a bare `uv pip` inside a member still reads that member's `.venv`.
Only directories named `.venv` below the repository root are considered, and the root `.venv` is
never offered.""")]
[group('python')]
py-rm-venvs yes="" dry_run="":
    ./ops/utils/scripts/py-rm-venvs.sh {{ if yes == "1" { "--yes" } else { "" } }} \
        {{ if dry_run == "1" { "--dry-run" } else { "" } }}

[arg("paths", help="Terraservice directories, relative to the current directory or absolute")]
[doc("Regenerates provider lock files for the given Terraservice paths, or all roots if none are given")]
[group('tofu')]
[no-cd]
tofu-locks *paths:
    {{ justfile_directory() }}/ops/utils/scripts/update-tofu-locks.sh {{ paths }}

[arg("paths", help="Terraservice directories, relative to the current directory or absolute")]
[doc("Upgrades providers within their constraints for the given Terraservice paths, or all roots if none are given")]
[group('tofu')]
[no-cd]
tofu-locks-upgrade *paths:
    {{ justfile_directory() }}/ops/utils/scripts/update-tofu-locks.sh --upgrade {{ paths }}

[arg("paths", help="Terraservice directories, relative to the current directory or absolute")]
[doc("Checks lock files for the given Terraservice paths, or all roots if none are given")]
[group('tofu')]
[no-cd]
tofu-locks-check *paths:
    {{ justfile_directory() }}/ops/utils/scripts/update-tofu-locks.sh --check {{ paths }}

[arg("paths", help="OpenTofu module or Terraservice directories, relative to the current directory or absolute")]
[doc("Regenerates documentation for the given OpenTofu module or Terraservice paths, or all of them if none are given")]
[group('tofu')]
[no-cd]
tofu-docs *paths:
    {{ justfile_directory() }}/ops/utils/scripts/update-tofu-docs.sh {{ paths }}

[arg("paths", help="OpenTofu module or Terraservice directories, relative to the current directory or absolute")]
[doc("Checks whether the documentation for the given OpenTofu module or Terraservice paths is up to date, or all of them if none are given")]
[group('tofu')]
[no-cd]
tofu-docs-check *paths:
    {{ justfile_directory() }}/ops/utils/scripts/update-tofu-docs.sh --check {{ paths }}

[doc("Removes the local db container")]
[group('database')]
remove-db:
    ./apps/utils/scripts/remove-local-db.sh

[doc("Creates the local db container")]
[group('database')]
create-db:
    ./apps/utils/scripts/create-bfd-db.sh

[arg("env", long, pattern=env_local_pattern, help=env_help)]
[doc("Migrate the v3 database using the specified env")]
[group('database')]
migrate-db env:
    #!/usr/bin/env bash
    set -Eeuo pipefail

    if [ "{{ env }}" = "local" ]; then
        just create-db
    fi
    BFD_ENV="{{ env }}" ./apps/bfd-db-migrator-ng/migrate.sh

[doc("Creates the mock IDR schema in the local db container")]
[group('database')]
create-mock-idr: (migrate-db "local")
    ./apps/utils/scripts/run-sql-script.sh ./apps/bfd-pipeline-idr/mock-idr.sql

[arg("profiles", long, help="Spring boot profiles to use (comma-separated)")]
[arg("seed-from", long, help="Loads data from the folder into the local db before starting the server")]
[arg("env", long, pattern=env_local_pattern, help=env_help)]
[doc("Run server-ng, optionally running the pipeline first if `seed-from` is provided")]
[group('server')]
server-ng env="local" profiles="" seed-from="":
    #!/usr/bin/env bash
    set -Eeuo pipefail

    if [ "{{ seed-from }}" != "" ]; then
        just pipeline --seed-from "{{ seed-from }}";
    fi
    BFD_ENV="{{ env }}" ./apps/bfd-server-ng/server.sh --profiles "{{ profiles }}"

[arg("update-snapshots", long, value="1", help="Update snapshots when running tests")]
[doc("Run unit and integration tests for server-ng")]
[group('server')]
server-ng-test update-snapshots="":
    cd ./apps/bfd-server-ng && mvn clean verify {{ if update-snapshots == "1" { "-DupdateSnapshot=" } else { "" } }}

[doc("""Open server-ng integration test logs.
These are useful to troubleshoot integration test failures.""")]
[group('server')]
server-ng-test-logs:
    code ./apps/bfd-server-ng/target/failsafe-reports/logs

[doc("Open server-ng swagger page. Local server must be running first.")]
[group('server')]
swagger:
    open http://localhost:8080/v3/fhir/swagger-ui/

[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("Run the synthetic data migrator")]
[group('database')]
migrate-synthetic env:
    BFD_ENV="{{ env }}" ./apps/bfd-db-migrator-synthetic/migrate.sh

[arg("tables", long, help="Comma-separated list of tables to load. Must match BFD table name with schema. ex: idr.claim_rx")]
[arg("seed-from", long, help="Directory to load synthetic CSV files from")]
[arg("sql-log", long, value="1", help="Enable SQL query logging")]
[arg("truncate", long, value="1", help="When enabled, truncates the source env before loading new data")]
[arg("env", long, pattern=env_local_pattern, help=env_help)]
[arg("source-env", long, pattern=f"{{ env_pattern }}?", help="""Override the source environment to load data from.
Data from the `seed-from` param will be loaded here.""")]
[arg("log-level", long, pattern="(debug|info|warning|error)", help="Change log level")]
[doc("""Runs the IDR pipeline. Optionally seeding new synthetic data into the environment
when the `seed-from` param is supplied. When `--env` is "local", `--source-env` can be used
to load data from a different env into your local db.
""")]
[group('pipeline')]
[no-cd]
pipeline env="local" source-env="" seed-from="" sql-log="0" log-level="info" tables="" *truncate:
    #!/usr/bin/env bash
    set -Eeuo pipefail

    if [ "{{ env }}" = "local" ]; then
        just create-mock-idr
    fi
    root="$(git rev-parse --show-toplevel)"
    seed_from={{ if seed-from == "" { "" } else { f"$($root/apps/utils/scripts/relative-to-absolute.sh {{ seed-from }})" } }}
    BFD_ENV="{{ env }}" IDR_SQL_LOG="{{ sql-log }}" IDR_LOG_LEVEL="{{ log-level }}" IDR_TABLES="{{ tables }}" \
        "$root/apps/bfd-pipeline-idr/run-pipeline.sh" \
        {{ if source-env != "" { f"--source-env {{ source-env }}" } else { "" } }} \
        {{ if seed-from != "" { "--seed-from \"$seed_from\"" } else { "" } }}
        {{ if truncate == "1" { "--truncate" } else { "" } }}

[arg('test-name', long)]
[doc("Runs tests for the IDR pipeline")]
[group("pipeline")]
pipeline-tests test-name="":
    cd ./apps/bfd-pipeline-idr && uv run pytest \
    {{ if test-name != "" { f"test/test_pipeline.py::{{ test-name }}" } else { "" } }}

[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("Dump all data from the Snowflake database into local CSVs")]
[group('pipeline')]
extract-snowflake env:
    cd ./apps/bfd-pipeline-idr && BFD_ENV="{{ env }}" ./extract-snowflake.sh

[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("Compares claims in BFD and IDR and verifies the data matches. Used for fuzz testing the pipeline.")]
[group('pipeline')]
idr-bfd-validator env:
    cd ./apps/utils/idr-bfd-validator && BFD_ENV="{{ env }}" ./run-validator.sh

[doc("Runs the backfill pipeline in prod")]
[group('pipeline')]
run-backfill-pipeline:
    cd ./ops/services/04-idr-pipeline && ./run-backfill.sh

[doc("installs fhir validator jar to model project")]
[group('model')]
install-fhir-validator:
    ./hooks/install-fhir-validator.sh

[doc("installs npm dependencies for the model project")]
[group('model')]
install-model-dependencies:
    just install-fhir-validator
    cd ./apps/bfd-model-idr && npm install

[doc("Compiles sushi files")]
[group('model')]
sushi: install-model-dependencies
    cd ./apps/bfd-model-idr && npm run sushi-build

[doc("Starts matchbox using docker compose")]
[group('model')]
start-matchbox:
    @echo "Starting matchbox. Run 'just matchbox-logs' to see log output\n"
    docker build -f ./apps/bfd-model-idr/Dockerfile -t setup-matchbox:latest .
    cd ./apps/bfd-model-idr && docker compose up -d

[doc("Waits for matchbox to be ready")]
[group('model')]
_wait-for-matchbox: start-matchbox
    cd ./apps/bfd-model-idr && uv run wait_for_matchbox.py

[doc("Uploads sushi files to matchbox")]
[group('model')]
upload-sushi: sushi _wait-for-matchbox
    cd ./apps/bfd-model-idr && uv run upload_sushi.py

[doc("Stops the matchbox docker compose project")]
[group('model')]
stop-matchbox:
    cd ./apps/bfd-model-idr && docker compose down

[doc("Shows logs from matchbox")]
[group('model')]
matchbox-logs:
    cd ./apps/bfd-model-idr && docker compose logs --follow

[arg("type", long, help="Resource type to generate")]
[arg("all", long, value="1", help="Generate all resources")]
[doc("""Generates FHIR structure maps for a given resource.
If `--all` is supplied, all resources will be generated.
If no arguments are supplied, you can pick the resource interactively.""")]
[group('model')]
generate-structure-map type="" *all: upload-sushi
    cd ./apps/bfd-model-idr && ./gen-structure-map.sh --type="{{ type }}" \
        {{ if all == "1" { "--all" } else { "" } }}

[arg("input", long, help="Input file to use instead of the resource's sample")]
[arg("output", long, help="File to save the output")]
[arg("resource", long, help="Resource to transform")]
[arg("all", long, value="1", help="Transform all resources")]
[arg("profile-type", long, pattern="Basis|Regular|CMS", help="""Profile to transform with.
Profiles affect the elements returned in the resource""")]
[doc("""Runs the FHIR transform for a given resource.
If `--all` is supplied, all resources will be generated.
If no arguments are supplied, you can pick the resource interactively.""")]
[group('model')]
fhir-transform resource="" profile-type="CMS" input="" output="" *all: upload-sushi
    cd ./apps/bfd-model-idr && ./fhir-transform.sh --resource "{{ resource }}" \
        --profile-type "{{ profile-type }}" \
        {{ if input != "" { f"--input {{ input }}" } else { "" } }} \
        {{ if output != "" { f"--output {{ output }}" } else { "" } }} \
        {{ if all == "1" { "--all" } else { "" } }}

[arg("input", long, help="Directory to find claim CSV inputs")]
[arg("output", long, help="Directory to save the output")]
[arg("clm-uniq-id", long, help="Claim ID to transform")]
[arg("generate", long, value="1", help="Generate fresh synthetic data and transform every claim in it")]
[arg("patients", long, pattern="\\d+", help="Number of patients to generate with --generate")]
[arg("profile-type", long, pattern="Basis|Regular|CMS", help="""Profile to transform with.
Profiles affect the elements returned in the resource""")]
[doc("Generates samples for synthetic claims and runs the FHIR transform on them, generating FML output for parity testing")]
[group('model')]
fml-transform clm-uniq-id="" generate="" patients="5" input="apps/bfd-pipeline-idr/test_samples2" output="apps/bfd-model-idr/out/claims" profile-type="CMS": upload-sushi
    ./apps/bfd-model-idr/fml-transform.sh \
        {{ if input != "" { f"--input {{ input }}" } else { "" } }} \
        {{ if output != "" { f"--output {{ output }}" } else { "" } }} \
        --clm-uniq-id="{{ clm-uniq-id }}" \
        {{ if generate == "1" { "--generate" } else { "" } }} \
        --patients "{{ patients }}" \
        --profile-type "{{ profile-type }}"

[arg("clm-uniq-id", long, help="Claim ID to compare. Compares every claim in the FML output if not set")]
[doc("""Compares server generated EoBs against the FML output generated by fml-transform. Puts patch files into
bfd-model-idr/out/claims""")]
[group('model')]
fml-server-parity clm-uniq-id="":
    cd ./apps/bfd-server-ng && mvn verify -Dit.test=FmlServerParityIT -Dits.fml.parity=true \
        -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false \
        {{ if clm-uniq-id != "" { f"-Dits.fml.claim.id={{ clm-uniq-id }}" } else { "" } }}

[arg("resource", long, help="Resource to test")]
[arg("all", long, value="1", help="Test all resources")]
[doc("""Runs the FHIR conformance test for a given resource.
If `--all` is supplied, all resources will be generated.
If no arguments are supplied, you can pick the resource interactively.""")]
[group('model')]
conformance-test resource="" *all: upload-sushi
    cd ./apps/bfd-model-idr && ./conformance-test.sh --resource "{{ resource }}" \
        {{ if all == "1" { "--all" } else { "" } }}

[doc("Generates the v3 data dictionary")]
[group('model')]
generate-data-dictionary: sushi
    cd ./apps/bfd-model-idr && uv run gen-dd

[arg("utn", long, help="UTN to generate sample with")]
[arg("source-directory", long, help="Directory to find prior auth CSV inputs")]
[arg("output-directory", long, help="Directory to save the output")]
[doc("Generates sample prior auth data to feed into the FHIR transform scripts")]
[group('model')]
generate-prior-auth-sample utn source-directory="" output-directory="":
    cd apps/bfd-model-idr && uv run generate-prior-auth-sample \
        --utn "{{ utn }}" \
        {{ if source-directory != "" { f"--source-directory {{ source-directory }}" } else { "" } }} \
        {{ if output-directory != "" { f"--output-directory {{ output-directory }}" } else { "" } }}

[arg("clm-uniq-id", long, help="Claim ID to generate sample with")]
[arg("source-directory", long, help="Directory to find claim CSV inputs")]
[arg("output-directory", long, help="Directory to save the output")]
[doc("Generates sample EOB data to feed into the FHIR transform scripts")]
[group('model')]
generate-eob-sample clm-uniq-id source-directory="" output-directory="":
    cd apps/bfd-model-idr && uv run generate-eob-sample \
        --clm-uniq-id "{{ clm-uniq-id }}" \
        {{ if source-directory != "" { f"--source-directory {{ source-directory }}" } else { "" } }} \
        {{ if output-directory != "" { f"--output-directory {{ output-directory }}" } else { "" } }}

[arg("bene-sk", long, help="Bene key to generate sample with")]
[arg("source-directory", long, help="Directory to find bene CSV inputs")]
[arg("output-directory", long, help="Directory to save the output")]
[doc("Generates sample bene data to feed into the FHIR transform scripts")]
[group('model')]
generate-bene-sample bene-sk source-directory="" output-directory="":
    cd apps/bfd-model-idr && uv run generate-bene-sample \
        --bene-sk "{{ bene-sk }}" \
        {{ if source-directory != "" { f"--source-directory {{ source-directory }}" } else { "" } }} \
        {{ if output-directory != "" { f"--output-directory {{ output-directory }}" } else { "" } }}

[arg("type", long, help="Type to run. Acceptable values: pharmacy|inpatient|outpatient|outpatient-non-clinician")]
[arg("keepfiles", long, value="1", help="Boolean to delete temp files for debugging.")]
[doc("Generates CMS Profile Structure Definitions")]
[group('model')]
gen-structure-def type="" *keepfiles: upload-sushi
    #!/usr/bin/env bash
    set -Eeuo pipefail

    source "./apps/utils/scripts/local-constants.sh"
    cd apps/bfd-model-idr && ./gen-profile-structure-def.sh \
        {{ if keepfiles == "1" { f"--keep-tmp-files" } else { "" } }} \
        {{ if type != "" { f"--type {{ type }}" } else { "" } }}

[doc("Downloads and unzips Fhir Structure Definitions")]
[group('model')]
download-fhir-def:
    cd apps/bfd-model-idr/src/gen_structure_def && ./download-fhir-def.sh

[arg("bene-sk", long, help="Bene key to generate sample with")]
[arg("source-directory", long, help="Directory to find bene CSV inputs")]
[arg("output-directory", long, help="Directory to save the output")]
[arg("parts", long, pattern="(A|B|C|D|DUAL)?", help="Parts request comma delimited without spaces.")]
[doc("Generates sample coverage data to feed into the FHIR transform scripts")]
[group('model')]
generate-coverage-sample bene-sk parts="" source-directory="" output-directory="":
    cd apps/bfd-model-idr && uv run generate-coverage-sample \
        --bene-sk "{{ bene-sk }}" \
        {{ if parts != "" { f"--parts {{ parts }}" } else { "" } }} \
        {{ if source-directory != "" { f"--source-directory {{ source-directory }}" } else { "" } }} \
        {{ if output-directory != "" { f"--output-directory {{ output-directory }}" } else { "" } }}

paths_help := """Paths to CSVs or directories including CSVs that will be regenerated/updated with new
    columns. Updates are idempotent, meaning that passing in an existing table/CSV without
    any new columns being added to the synthetic data generation will result in a
    byte-identical output file. Take care to avoid providing a partial set of tables with
    foreign key constraints (e.g. BENE_SK) without providing the root table as this could
    result in broken output data"""
out_dir_help := "Directory to write generated CSV files to"
overwrite_help := """Overwrites fields when regenerating synthetic data. For Snowflake flow, use comma
    separated TABLE.FIELD entries e.g. CLM.CLM_PMT_AMT. For CSV flow, use SYNTHETIC_FILE_NAME.FIELD."""
claims_help := """If this is a regeneration flow, it will automatically regenerate claims after patient
    generation using the specified paths. If no paths were provided then it generates claims data from scratch only using the
    freshly generated BENE_HSTRY and CNTRCT_PBP_NUM"""
force_ztm_help := """Allow zero-to-many rows (e.g. BENE_ENTLMT, c/d data, etc.) for a patient loaded from
    a file to be generated. This will introduce new rows for patients that previously had none. Useful if not all tables
    for a patient have been generated yet."""
patients_help := """Number of NEW patients to generate. Does not affect patients regenerated when a BENE_HSTRY file is provided"""
exclude_empty_help := """Treat empty column values as non-existent and allow the generator to generate new values"""

[arg("paths", help=paths_help)]
[arg("out-dir", long, help=out_dir_help)]
[arg("overwrite", long, help=overwrite_help)]
[arg("claims", long, value="1", help=claims_help)]
[arg("force-ztm", long, value="1", help=force_ztm_help)]
[arg("patients", long, pattern="\\d*", help=patients_help)]
[arg("exclude-empty", long, value="1", help=exclude_empty_help)]
[doc("""Generates patient data using the IDR schema to feed into the BFD pipeline.
The `paths` argument can be used to add columns to existing files.
Alternatively, use `--patients` to generate new patients.""")]
[group('model')]
[no-cd]
patient-generator patients="" claims="" exclude-empty="" force-ztm="" overwrite="" out-dir="" *paths: create-db create-mock-idr (_patient-generator patients claims exclude-empty force-ztm overwrite out-dir paths) remove-db

[arg("paths")]
[arg("claims", long, value="1")]
[arg("exclude-empty", long, value="1")]
[arg("force-ztm", long, value="1")]
[arg("out-dir", long)]
[arg("overwrite", long)]
[arg("patients", long, pattern="\\d*")]
_patient-generator patients="" claims="" exclude-empty="" force-ztm="" overwrite="" out-dir="" *paths:
    #!/usr/bin/env bash
    set -Eeuo pipefail

    root="{{ justfile_directory() }}"
    paths={{ if paths == "" { "" } else { f"$($root/apps/utils/scripts/relative-to-absolute.sh {{ paths }} )" } }}

    if [[ "{{ out-dir }}" == "" ]]; then
        out_dir="$root/apps/bfd-model-idr/out"
    else
        out_dir="$("$root/apps/utils/scripts/relative-to-absolute.sh" "{{ out-dir }}")"
    fi

    source "$root/apps/utils/scripts/local-constants.sh"

    cd "$root/apps/bfd-model-idr" && uv run bfd-synthetic-generator/patient_generator.py $paths \
        --out-dir "$out_dir" \
        {{ if patients != "" { f"--patients {{ patients }}" } else { "" } }} \
        {{ if claims == "1" { "--claims" } else { "" } }} \
        {{ if exclude-empty == "1" { "--exclude-empty" } else { "" } }} \
        {{ if force-ztm == "1" { "--force-ztm" } else { "" } }} \
        --overwrite "{{ overwrite }}"

samhsa_help := "Enable or disable generation of SAMHSA-related data"
min_claims_help := "Minimum number of claims to generate per person"
max_claims_help := "Maximum number of claims to generate per person"
bene_sk_mode_help := """Sets the mode for which input files from which distinct BENE_SKs are read. 'bene_hstry'
    indicates that BENE_SKs are only loaded from BENE_HSTRY, 'clm' indicates loading from
    only from CLM. 'both' indicates loading from both"""
pac_gen_help := """Generate new partially-adjudicated claims data based on choice. `no` will never generate
    pac data, `if_none`` will generate if the input claims data has no pac CLMs, and
    `always` will force the generation always"""

[arg("paths", help=paths_help)]
[arg("out-dir", long, help=out_dir_help)]
[arg("overwrite", long, help=overwrite_help)]
[arg("samhsa", long, value="1", help=samhsa_help)]
[arg("min-claims", long, pattern="\\d+", help=min_claims_help)]
[arg("max-claims", long, pattern="\\d+", help=max_claims_help)]
[arg("pac-gen", long, pattern="(no|if_none|always)", help=pac_gen_help)]
[arg("bene-sk-mode", long, pattern="(bene_hstry|clm|both)", help=bene_sk_mode_help)]
[doc("""Generates claims data using the IDR schema to feed into the BFD pipeline.
The `paths` argument can be used to add columns to existing files.
Alternatively, if no claims files are provided in `paths`, new ones will be generated from scratch.""")]
[group('model')]
[no-cd]
claims-generator min-claims="5" max-claims="10" samhsa="" pac-gen="if_none" bene-sk-mode="both" overwrite="" out-dir="" *paths: sushi create-db create-mock-idr
    #!/usr/bin/env bash
    set -Eeuo pipefail
    trap 'just remove-db' EXIT

    root="{{ justfile_directory() }}"
    paths={{ if paths == "" { "" } else { f"$($root/apps/utils/scripts/relative-to-absolute.sh {{ paths }} )" } }}

    if [[ "{{ out-dir }}" == "" ]]; then
        out_dir="$root/apps/bfd-model-idr/out"
    else
        out_dir="$("$root/apps/utils/scripts/relative-to-absolute.sh" "{{ out-dir }}")"
    fi

    source "$root/apps/utils/scripts/local-constants.sh"

    cd "$root/apps/bfd-model-idr" && uv run bfd-synthetic-generator/claims_generator.py $paths \
        --out-dir "$out_dir" \
        --bene-sk-mode "{{ bene-sk-mode }}" \
        {{ if samhsa == "1" { "--samhsa" } else { "" } }} \
        --max-claims "{{ max-claims }}" \
        --min-claims "{{ min-claims }}" \
        --pac-gen "{{ pac-gen }}" \
        --overwrite "{{ overwrite }}"

[arg("database", long, help="Optional database name override for testing purposes by bypassing AWS SSM")]
[arg("overwrite", long, help=overwrite_help)]
[arg("claims", long, value="1", help=claims_help)]
[arg("samhsa", long, value="1", help=samhsa_help)]
[arg("truncate", long, value="1", help="Truncate tables and generate from scratch instead of regenerating")]
[arg("force-ztm", long, value="1", help=force_ztm_help)]
[arg("env", long, pattern=env_pattern, help=env_help)]
[arg("patients", long, pattern="\\d+", help=patients_help)]
[arg("exclude-empty", long, value="1", help=exclude_empty_help)]
[arg("min-claims", long, pattern="\\d+", help=min_claims_help)]
[arg("max-claims", long, pattern="\\d+", help=max_claims_help)]
[arg("batch-size", long, pattern="\\d+", help="Batch size of benes and claims to process")]
[arg("pac-gen", long, pattern="(no|if_none|always)", help=pac_gen_help)]
[arg("bene-sk-mode", long, pattern="(bene_hstry|clm|both)", help=bene_sk_mode_help)]
[doc("Loads Snowflake synthetic credentials from SSM, then deploys and runs the synthetic generator stored procedure.")]
[group('model')]
deploy-generator-sproc env database="" overwrite="" patients="0" exclude-empty="" batch-size="50000" claims="" min-claims="5" max-claims="5" samhsa="" pac-gen="if_none" bene-sk-mode="both" force-ztm="" truncate="": sushi
    #!/usr/bin/env bash
    set -Eeuo pipefail

    root="$(git rev-parse --show-toplevel)"
    export BFD_ENV="{{ env }}"
    {{ if database != "" { "export IDR_DATABASE=\"" + database + "\"" } else { "" } }}
    source "$root/apps/utils/scripts/load-idr-credentials.sh" synthetic

    cd "$root/apps/bfd-model-idr" && uv run bfd-synthetic-generator/deploy_generator_sproc.py \
        --patients "{{ patients }}" \
        {{ if claims == "1" { "--claims" } else { "" } }} \
        --min-claims "{{ min-claims }}" \
        --max-claims "{{ max-claims }}" \
        {{ if samhsa == "1" { "--samhsa" } else { "" } }} \
        --pac-gen "{{ pac-gen }}" \
        --bene-sk-mode "{{ bene-sk-mode }}" \
        {{ if truncate == "1" { "--truncate" } else { "" } }} \
        --batch-size "{{ batch-size }}" \
        {{ if force-ztm == "1" { "--force-ztm" } else { "" } }} \
        --overwrite "{{ overwrite }}"

[arg("source", long, help="Database to clone from e.g. BFD_TEST")]
[arg("target", long, help="Database to clone to create or replace e.g. BFD_SANDBOX")]
[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("Copy over all data from one synthetic database environment to the specified environments")]
[group('model')]
copy-synthetic-data env source target:
    cd ./apps/bfd-model-idr/bfd-synthetic-generator && BFD_ENV="{{ env }}" ./copy-synthetic-data.sh \
        --source "{{ source }}" \
        --target "{{ target }}"

[arg("source", help="Original synthetic CSV file or directory")]
[arg("target", help="Regenerated synthetic CSV file or directory to check (omit with --target-branch)")]
[arg("target-branch", long="target-branch", help="Git branch to compare a single SOURCE file against, e.g. origin/master")]
[doc("""Diffs synthetic CSV files to detect mismatches: two directories, two files,
or one file against its version on --target-branch""")]
[group('model')]
[no-cd]
diff-synthetic-files source target="" target-branch="": create-db create-mock-idr
    #!/usr/bin/env bash
    set -Eeuo pipefail
    trap 'just remove-db' EXIT

    root="{{ justfile_directory() }}"
    src={{ quote(source) }}
    tgt={{ quote(target) }}
    target_branch={{ quote(target-branch) }}

    [[ "$src" = /* ]] || src="$PWD/$src"
    args=("$src")
    if [[ -n "$tgt" ]]; then
        [[ "$tgt" = /* ]] || tgt="$PWD/$tgt"
        args+=("$tgt")
    fi
    if [[ -n "$target_branch" ]]; then
        args+=(--target-branch "$target_branch")
    fi

    source "$root/apps/utils/scripts/local-constants.sh"

    cd "$root/apps/bfd-model-idr"
    uv run bfd-synthetic-generator/diff-synthetic-files.py "${args[@]}"

_diff-synthetic-files source-directory target-directory:
    #!/usr/bin/env bash
    set -Eeuo pipefail
    trap 'just remove-db' EXIT

    root="{{ justfile_directory() }}"
    source="$("$root/apps/utils/scripts/relative-to-absolute.sh" "{{ source-directory }}")"
    target="$("$root/apps/utils/scripts/relative-to-absolute.sh" "{{ target-directory }}")"

    source "$root/apps/utils/scripts/local-constants.sh"

    cd "$root/apps/bfd-model-idr"
    uv run bfd-synthetic-generator/diff-synthetic-files.py "$source" "$target"

[doc("""Ensure synthetic data regeneration remains idempotent by generating data from scratch,
regenerating them, and running the diff script all in one command.""")]
[group('model')]
[no-cd]
verify-regeneration-idempotency: create-db create-mock-idr
    #!/usr/bin/env bash
    set -Eeuo pipefail

    patients="100"
    claims="1"
    root="{{ justfile_directory() }}"
    source_directory="apps/bfd-model-idr/temp-original-csvs"
    target_directory="apps/bfd-model-idr/temp-regenerated-csvs"

    just _patient-generator --patients "$patients" --claims --out-dir "$source_directory"
    just _patient-generator --claims --out-dir "$target_directory" "$source_directory"
    just _diff-synthetic-files "$source_directory" "$target_directory"

    echo "Generated files can be found in:"
    echo "  Original:    $root/$source_directory"
    echo "  Regenerated: $root/$target_directory"

[arg("users", long, help="Peak number of concurrent Locust users")]
[arg("tablesample", long, help="Percent of table to sample")]
[arg("headless", long, value="1", help="Run in headless mode (outputs in the terminal instead of the web UI)")]
[arg("env", long, pattern=env_pattern, help=env_help)]
[doc("Runs locust regression tests against the specified env")]
[group('regression')]
regression-test env users="1" tablesample="" headless="":
    BFD_ENV="{{ env }}" apps/utils/locust_tests/regression.sh \
        --users "{{ users }}" \
        {{ if tablesample != "" { "--table-sample-percent " + tablesample } else { "" } }} \
        {{ if headless != "" { "--headless" } else { "" } }}

[arg("tablesample", long, help="Percent of the table to sample")]
[arg("limit", long, pattern="\\d+", help="Limit of unique claim IDs (not necessarily beneficiaries) to return from queries")]
[arg("concurrency", long, pattern="\\d+", help="Number of concurrent requests to make against the v3 Server")]
[arg("env", long, pattern=env_local_pattern, help=env_help)]
[doc("Runs SAMHSA regression tests against the specified env")]
[group('regression')]
samhsa-regression-test env tablesample="10" limit="300" concurrency="10":
    BFD_ENV="{{ env }}" apps/utils/samhsa-regression-tests/regression.sh \
        --tablesample "{{ tablesample }}" \
        --limit "{{ limit }}" \
        --concurrency "{{ concurrency }}"
