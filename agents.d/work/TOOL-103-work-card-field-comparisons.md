# TOOL-103 — Compare numeric work card fields

**Work card protocol: 5**

## Goal

Extend [TOOL-97's field filtering](../work_completed/TOOL-97-work-card-field-filter.md) so a caller can select cards by a numeric threshold, such as a configured `size` field less than 5, without introducing a general query language.

## Flow

1. A caller configures a field using an existing source and requests a comparison and numeric value through the core, CLI, or Gradle plugin. Existing filters use exact, case-sensitive text equality.
2. Shared listing behavior extracts the field value and compares it with the threshold; adapters report matching cards within the selected active/archived scope. Existing equality filters and unfiltered listings remain unchanged.

## Constraints and acceptance evidence

- Keep the first version to numeric `<`, `<=`, `>`, and `>=` comparisons against a single field and threshold. Compare decimal numbers numerically, so 2 is less than 10. Define the accepted numeric syntax consistently in core and document it; do not infer dates, units, or types from arbitrary text. Repositories can extract a number with an existing section pattern or store a numeric frontmatter value.
- Missing or nonnumeric card values do not match a numeric comparison. An invalid threshold or operator fails with a useful message. Preserve TOOL-97's validation of field names and its missing-value behavior; the display placeholder is never compared. Document these rules, including that values like `2 hours` need a numeric capture rather than automatic unit conversion.
- Exercise a representative numeric field and boundary equality, numeric ordering, missing and nonnumeric values, invalid requests, empty results, and existing equality behavior in shared tests across core and both adapters. Check status selection and CLI settings-file/flag behavior where affected. Apply [tool design](../context/TOOL_DESIGN.md), document the interfaces, and run the repository check.
- Keep one filter per listing. Multiple conditions, ranges, date comparisons, unit conversion, text ordering, and configurable type systems are outside this card; add them only for a demonstrated use case in separate work.

## Plan

1. Current owner: the agent picking up this card. Choose a small operator interface and decimal syntax, then deliver numeric comparisons through core and both adapters together, preserving existing callers.

## Execution log

- 2026-12-11: Created as a focused follow-up to TOOL-97; numeric thresholds cover the requested less-than use case without a general expression language.
