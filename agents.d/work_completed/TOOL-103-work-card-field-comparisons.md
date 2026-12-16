# TOOL-103 — Compare numeric work card fields

**Work card protocol: 5**

## Goal

Extend [TOOL-97's field filtering](../work_completed/TOOL-97-work-card-field-filter.md) so a caller can select cards by a numeric threshold, such as a configured `size` field less than 5, without introducing a general query language.

## Flow

1. A caller configures a field using an existing source and requests `lt`, `lte`, `gt` or `gte` and a signed decimal value through the core, CLI, or Gradle plugin. Existing filters use exact, case-sensitive text equality.
2. Shared listing behavior extracts the field value and compares it with the threshold; adapters report matching cards within the selected active/archived scope. Existing equality filters and unfiltered listings remain unchanged.

## Constraints and acceptance evidence

- Keep the first version to numeric `<`, `<=`, `>`, and `>=` comparisons against a single field and threshold. Compare decimal numbers numerically, so 2 is less than 10. Define the accepted numeric syntax consistently in core and document it; do not infer dates, units, or types from arbitrary text. Repositories can extract a number with an existing section pattern or store a numeric frontmatter value.
- Missing or nonnumeric card values do not match a numeric comparison. An invalid threshold or operator fails with a useful message. Preserve TOOL-97's validation of field names and its missing-value behavior; the display placeholder is never compared. Document these rules, including that values like `2 hours` need a numeric capture rather than automatic unit conversion.
- Exercise a representative numeric field and boundary equality, numeric ordering, missing and nonnumeric values, invalid requests, empty results, and existing equality behavior in shared tests across core and both adapters. Check status selection and CLI settings-file/flag behavior where affected. Apply [tool design](../context/TOOL_DESIGN.md), document the interfaces, and run the repository check.
- Keep one filter per listing. Multiple conditions, ranges, date comparisons, unit conversion, text ordering, and configurable type systems are outside this card; add them only for a demonstrated use case in separate work.

## Outcome

Delivered a single optional numeric comparison. Omitting the operator preserves exact text matching.

### Component map

- [CLI list](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) reads `--filter-operator` or `filterOperator` through the existing settings source. [Gradle listWorkCards](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) passes the same option to `workCardFilter` with the field and value.
- [Core listing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) validates the request before scanning. It resolves the configured field once, compares extracted values within the selected directories and applies display defaults after ordering. Normalized signed digits preserve decimal precision on both targets. The [field filtering rules](../../tools/work-cards-plugin/README.md#filter-by-a-field) document the syntax.

### Test walkthrough

- [CLI operatorFlagOverridesSettingsWithinArchivedSelection](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) changes the settings comparison from below to above 5 and expects only the larger archived card.
- [Shared scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) exercise packaged CLI flags and settings, Gradle TestKit and direct core. `lessThanExcludesBoundaryUnitsAndMissingValues` selects 2 below 10 and excludes a numeric placeholder. `inclusiveUpperBoundMatchesEquivalentDecimals` accepts padded equality. `greaterThanLimitReturnsEmptyReport` checks strict exclusion. `inclusiveLowerBoundDistinguishesNegativeFractions` distinguishes decimals beyond double precision.
- `rejectsUnknownFilterOperator` and `rejectsNonDecimalThreshold` require specific diagnostics. `filterUsesExactExtractedValueAndExcludesMissing` and `unknownFilterFieldFails` retain the original text and field contracts.

## Execution log

- 2026-12-11: Created as a focused follow-up to TOOL-97; numeric thresholds cover the requested less-than use case without a general expression language.

- 2026-12-16: Used shell-safe operator names and normalized digits to avoid floating-point rounding. Testmints review confirmed that bypassing the operator fails every new shared numeric scenario. Whole-change review kept filtering before card conversion and verified the old JVM constructor and copy signatures with javap. JVM, Node.js, TestKit and repository check passed. IDEA formatted both READMEs and flagged only the existing sample card path. Gradle checked Markdown links.
