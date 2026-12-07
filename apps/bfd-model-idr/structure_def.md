The `structureDef` node is read from the source YAML inside each top-level node
(`node.get("structureDef")`) and processed in `process_node()`. This section
documents every field it supports, including its nested children.

### Top-Level YAML Node

The outer object read from the source YAML. `structureDef` is one key on it.

| Field | Type | Used For |
|---|---|---|
| `profiles` | `list[str]` | Filters which nodes apply to `self.profile` |
| `structureDef` | `dict` | The element definition payload (see below) |
| `appliesTo` | `list[str]` | Filters nodes against `self.applies_to` |
| `sources` | `list[str]` | Filters nodes against `self.sources` |
| `sourceColumn` | `str` | Becomes `column_name`; falls back to `inputPath` parsing if absent |
| `inputPath` | `str` | Dotted path parsed by `parse_path()`; becomes `el.short` |

### `structureDef` Fields

| Field | Type | Maps To | Notes |
|---|---|---|---|
| `id` | `str` | `ElementDefinition.id` | |
| `path` | `str` | `ElementDefinition.path` | Also drives slicing/sorting lookups |
| `min` | `int` | `ElementDefinition.min` | Defaults to `0` |
| `max` | `str` | `ElementDefinition.max` | Defaults to `"1"` |
| `isSummary` | `bool` | `ElementDefinition.isSummary` | `None` if falsy |
| `mustSupport` | `bool` | `ElementDefinition.mustSupport` | `None` if falsy |
| `sliceName` | `str` | `ElementDefinition.sliceName` | `None` if falsy |
| `suppress` | `list[str]` | — | If any value matches `self.applies_to`, the node is skipped entirely |
| `proceedingEd` | `list[dict]` | — | Extended directly into `elements` *before* the main element is appended |
| `slicing` | `dict` (child) | → `process_slicing()` | See **Slicing** below |
| `pattern` | `dict` (child) | → `setattr(el, f"pattern{type}", detail)` | See **Pattern** below |
| `type` | `list[dict]` | `ElementDefinition.type` | Raw FHIR `ElementDefinitionType` list |
| `constraint` | `list[dict]` | `ElementDefinition.constraint` | Raw FHIR `ElementDefinitionConstraint` list |
| `binding` | `dict` | `ElementDefinition.binding` | Raw FHIR `ElementDefinitionBinding` |
| `mapping` | `list[dict]` | `ElementDefinition.mapping` | Raw FHIR `ElementDefinitionMapping` list |

#### Child: `slicing`

Consumed by `process_slicing()`, which builds a **separate** `ElementDefinition`
(the slicing "header" element) and raises if the same `path` is sliced twice.

| Field | Type | Maps To | Notes |
|---|---|---|---|
| `path` | `str` | `ElementDefinition.path` | Falls back to the parent node's `path` |
| `id` | `str` | `ElementDefinition.id` | Falls back to the parent node's `path` |
| `rules` | `str` | `ElementDefinitionSlicing.rules` | Defaults to `"open"` (FHIR values: `open`, `closed`, `openAtEnd`) |
| `ordered` | `bool` | `ElementDefinitionSlicing.ordered` | Defaults to `False` |
| `discriminator` | `list[dict]` | `ElementDefinitionSlicing.discriminator` | Cast to `list[ElementDefinitionSlicingDiscriminator]` |
| `min` | `int` | `ElementDefinition.min` | On the slicing header element itself |
| `max` | `str` | `ElementDefinition.max` | On the slicing header element itself |

#### Child: `pattern`

Applied with a dynamic attribute name — not a fixed FHIR field, but FHIR's
`pattern[x]` polymorphic field.

| Field | Type | Effect |
|---|---|---|
| `type` | `str` | Suffix appended to `pattern`, e.g. `"CodeableConcept"` → `patternCodeableConcept` |
| `detail` | `any` | Value assigned to that dynamic attribute |

#### Child: `type`, `constraint`, `binding`, `mapping`

These are passed through largely as-is into the corresponding `ElementDefinition`
attribute — the generator doesn't reshape them, so their structure is whatever the
standard FHIR R4B `ElementDefinition` schema expects for `type`, `constraint`,
`binding`, and `mapping` respectively.
