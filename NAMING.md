# Naming conventions

## General

- Prefer full words over abbreviations unless it's excessively long
- Acronyms are generally fine as long as they're well-known (e.g. National Claims History vs NCH)
- Prefer flattened directory structure over multi-level nesting (excessive nesting makes things hard to find)
- "BFD" is generally redundant as a prefix unless it's needed to disambiguate (e.g. BFD database vs IDR database)

## Shell Scripts

- File names - `kebab-case`
- Directory names - `kebab-case`
- Command line args - `kebab-case`
- Variable/function names - `snake_case`
- constants - `SCREAMING_SNAKE_CASE`

## Python

- File/module names - `snake_case`
- Directory names - `snake_case`
- Project name (in pyproject.toml) - `kebab-case`
- Code - follow linter rules

## Java

- File names - `PascalCase`
- Directory names - `camelCase`
- Code - follow linter rules

## Tofu

- File names - `kebab-case`
- Folder names - `kebab-case`
- Code - follow linter rules

## Justfile

- Recipe names - `kebab-case`
- Command line args - `kebab-case`

## Domain-Specific

### BFD Server Profiles

The default profile for any call will be CMS, so any CMS leaf entity is the maximum amount of mapped information, and at parity with what was before profile work.

At the moment, we're operating off of a ClaimDomain-Profile-Source convention for organizing the concrete leaf entities that represent profiles.
* e.g. `ClaimLineProfessionalCmsNch` (Professional-Cms-Nch)
* e.g. `AdjudicationInstitutionalBasisSharedSystems` (Institutional-Basis-SharedSystems)

#### Living naming convention expanded for data-to-fhir classes

**Template**: `data-type(s) | ? IDR-concept | fhir-concept | ? claim-domain | ? fhir-profile | ? claim-source`<br>
**Key**: `?` means optional given implementation specificity.<br>
**V3 Concepts**:
* claim-domains: `Institutional`, `Professional`
* fhir-profiles: `CMS` > `Regular` > `Basis`
* claim-sources: `NCH`, `SS` (super-group containing multiple sources agged into SharedSystems)

#### Naming Examples
**base-form** e.g.) `DateSupportingInfo` or `DateSupportingInfoInstitutional`
* e.g. in `claim.model.common`: `DateClaimOcrncSupportingInfo` using IDR Concept, omitting fhir-profile, claim-domain, and claim-source because intended to be common to all fhir-profiles, claim-types, and sources.
* e.g. in `claim.model.institutional`: `DateClaimOcrncSupportingInfoInstitutionalNch` omits only the fhir-profile piece; intended for all Institutional NCH fhir-profiles.

### Data Modeling

- Database table naming `idr.{table_type}_{table_subtype}_{source_system}`
  - Example: `idr.claim_institutional_nch`
- Pipeline model naming - match db table name, replace `.` with `_`
  - Example: `idr_claim_institutional_nch`
