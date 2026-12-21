<!-- markdownlint-disable MD013 -->

# `ops/utils/scripts`

Small utilities used by developers and by the `just` recipes. `just --list` shows which recipe calls which script.

- `build-image.sh`: builds any of the repository's container images locally with podman (see below).
- `lambda-error-metrics`: queries Lambda error metrics from CloudWatch.
- `publish-powertools-layer.sh`: builds the Powertools Lambda layer for python3.15, packs it, and publishes a layer version with the AWS CLI.
- `py-check.sh`: runs the four checks a Python change must pass against the workspace root, from any directory. Called by `just py-check`. Its `--no-baseline` flag lists the type findings the committed baseline suppresses.
- `py-rm-venvs.sh`: deletes the per-project `.venv` directories left over from before the workspace consolidation, asking before each one. Called by `just py-rm-venvs`.
- `py-test.sh`: runs the pytest suite of every workspace member that has tests. `--member <member>` runs one member, given by project name (for example `idr-pipeline`) or by a directory relative to the current directory (for example `apps/bfd-pipeline-idr`), and `--list` prints the names of the members that have tests. Called by `just py-test`. Members come from `uv workspace`, test files from `fd`. On macOS it needs Homebrew's bash and `fd`, both installed by `just bootstrap`.
- `py-workspace-lib.sh`: small shared library for utilities used by `py-test.sh` and `run-member-tests.sh`, so shared uv membership, test discovery, and test running logic is not duplicated. Sourced, not executed.
- `run-member-tests.sh`: runs the suites of the workspace members affected by a list of changed paths given as arguments. Called by the prek checks CI workflow with the changed files of a pull request; it is not a commit-time hook.
- `tofu-lib.sh`: small shared library for the OpenTofu repository layout. It turns caller-supplied paths into module or Terraservice directories relative to the repository root, recognizes Terraservice roots, lists the directories with a `tofu.tf`, and maps changed files to the Terraservice roots they affect. Sourced by `update-tofu-docs.sh`, `update-tofu-locks.sh`, and `hooks/tofu.sh`, not executed.
- `update-tofu-docs.sh`: regenerates OpenTofu documentation blocks in `ops/`. Optional directory arguments limit which module or Terraservice directories are updated. It reads each Terraservice root's `.terraform.lock.hcl` and rewrites linked registry providers that have lock entries from `latest` to their locked versions. Shared modules, Terraservice roots without a lock file, and providers without lock entries keep `latest` links. `--check` reports stale documentation without changing files. Called by the `tofu-docs` and `tofu-docs-check` recipes, and by the `tofu` prek hook, which passes `--check` in CI.
- `update-tofu-locks.sh`: regenerates the `.terraform.lock.hcl` files for the Terraservice roots. Optional directory arguments limit which roots are updated. Called by the `tofu` prek hook and the `just tofu-locks`, `just tofu-locks-upgrade`, and `just tofu-locks-check` recipes. It writes new lock files and entries for new providers while keeping locked versions, and fails when a changed constraint excludes a locked version. `--upgrade` moves every provider within its constraint, and `--check` verifies the committed lock files without changing them; the `tofu` hook passes `--check` in CI. If `tenv` is installed, it uses the tenv-managed binary, and otherwise the `tofu` on `PATH`.

## Building container images locally

`just docker-build <image>` builds one image with podman. It uses the same build matrix CI uses: `.github/workflows/build_container_images_matrix.json`. Anything in that file is buildable here. There is no separate list of images to keep up to date.

```sh
just docker-images                                        # what can be built, and from which Dockerfile
just docker-build bfd-platform-run-idr-pipeline           # build one image
./ops/utils/scripts/build-image.sh bfd-platform-run-idr-pipeline   # the same thing, without just
```

| Option | Effect |
|---|---|
| `--list` | Print every buildable image, its Dockerfile and its target platform, then exit. |
| `--tag <tag>` | Tag the image as `<name>:<tag>` in addition to `<name>`. Tag any base images built along the way the same way. Dockerfiles that declare `ARG base_version` are then built against `<tag>`. Without it the image is tagged `latest`. |
| `--platform <platform>` | Build for a different platform than the matrix entry. |
| `--no-base` | Do not build the base images the requested image depends on. |
| `--dry-run` | Print the podman command for each image in the chain, in the order the run would issue them. Exit without building. |

```sh
just docker-build bfd-platform-idr-pipeline --tag 2.999.0
just docker-build bfd-platform-idr-pipeline --dry-run    # the commands the run would issue, nothing executed
```

### Base images

`ops/images/bfd-platform-base-python` is the base of the IDR pipeline, the validator and the cert-stores image. Those Dockerfiles resolve `FROM bfd-platform-base-python:${base_version}` from the local image store. `build-image.sh` reads the Dockerfile, finds any base that is itself in the matrix, and builds it first. It is rebuilt on every run.

`--tag <tag>` sets the version used across the chain. The base is tagged `<tag>`. The derived image is built with `base_version=<tag>` so it uses that base rather than an untagged one from a previous run. With `--no-base` nothing is built for the bases, so the version the Dockerfile asks for must already be in the local image store. The script checks first and, when it is missing, says which image to build. `--dry-run` skips that check, because a dry run prints commands instead of acting on the local store. With `--no-base --dry-run` only the leaf command prints.
