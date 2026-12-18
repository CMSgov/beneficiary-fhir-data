<!-- markdownlint-disable MD013 -->

# BFD Ops

This module contains the infrastructure configuration for BFD.

## Provider lock files

Each Terraservice root has a committed `.terraform.lock.hcl`. The `tofu` prek hook regenerates the lock files for the Terraservices that a changed OpenTofu file belongs to, then regenerates the OpenTofu documentation. It covers every root for changes to `ops/providers.tf` or any module file, and every root in the affected family for changes to `ops/services/root.tofu.tf` or `ops/platform/root.tofu.tf`. Run `just tofu-locks` to regenerate every lock file. The recipe writes new lock files and entries for new providers while keeping locked versions, and fails when a changed constraint excludes a locked version. Run `just tofu-locks-upgrade` to move every provider to the newest version allowed by its constraint. Run `just tofu-locks-check` to verify the committed lock files without changing them.

Pass one or more Terraservice directories to these recipes to limit their scope. Paths can be absolute or relative to the current directory, for example `just tofu-locks-check ops/services/02-cluster`.

The deploy workflow runs `tofu init -lockfile=readonly`, so a provider change that is missing its lock update fails before the plan. In CI the `tofu` hook verifies the committed files instead of rewriting them.

Provider versions for the shared providers are declared once in `ops/providers.tf`. That file is symlinked into `bfd-terraservice` and `bfd-platform-service`, so every Terraservice inherits the same providers and versions. The constraints pin major and minor versions and allow patch updates.

Shared modules under `terraform-modules` do not have lock files. Their provider requirements are resolved into each Terraservice root.

## Updating documentation

Run `just tofu-docs` to update the OpenTofu module and Terraservice documentation. Pass one or more module or Terraservice directories to update only those directories. Paths can be absolute or relative to the current directory. Run `just tofu-docs-check` to report outdated documentation without changing files.
