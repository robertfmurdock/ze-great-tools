# TOOL-97 — Filter work cards by configured fields

**Work card protocol: 5**

## Goal

Let a caller filter a work card listing by a repository-configured field and value, so teams can select work using their own metadata without a hard-coded process or status model.

## Flow

1. A caller supplies the workspace, active/archived selection, configured fields, and a field filter through the core, CLI, or Gradle plugin. Today listings can display configured fields but select only by active, archived, or all.
2. Shared listing behavior applies the filter to the configured field and returns matching cards; each adapter reports the same result and preserves existing output when no filter is requested.

## Constraints and acceptance evidence

- Define and document matching, unknown field names, missing values, and empty results. Exercise a repository-defined field from an existing supported source rather than a built-in status. Preserve configured field reporting and active/archived selection.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md).
- This card can proceed independently of the [cross-feature design review](../work_completed/TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

Design review: Filter by the configured field name and its extracted value, independently of active/archived selection. Today extraction substitutes `missing` before returning the value, so filtering the display text would confuse an absent value with a real identical value. Choose and document missing-value semantics and whether matching is exact or normalized; reject unknown or duplicate configured names rather than silently selecting an arbitrary definition. Keep unfiltered output unchanged.

## Plan

1. Delivered: exact field-value filtering through core, CLI, and Gradle, with missing values excluded and invalid configurations rejected.

## Execution log

- 2026-12-11: Split from TOOL-94 to make field filtering independently deliverable.
- 2026-12-11: Chose case-sensitive exact matching on extracted values; missing display text is not a value. Duplicate field names fail even without a filter. Shared scenarios cover matching, empty results, unknown fields, and duplicates across core and adapters. CLI scenarios cover settings overrides, archived selection, and incomplete filters.

## Closeout review

- **Component map:** The [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) and [Gradle task](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) pass the requested field and value to [core listing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt), which validates names, selects locations, extracts values, filters, and renders the existing report.
- **Test walkthrough:** [Shared field scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) run against core, plugin, and CLI, proving exact matches, missing-value exclusion, empty results, and invalid names. [CLI scenarios](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) exercise settings override, archived selection, and incomplete options.
- **Review:** Testmints review checked that matching scenarios distinguish real values from missing placeholders and case differences, and failures require the expected message. Production review removed a second file read so filtering and reporting use the same snapshot. README links are checked by Gradle; IDEA reports only pre-existing example-link warnings in the plugin README.
