# TOOL-117 — Simplify the Work Cards listing pipeline

**Work card protocol: 5**

## Goal

Make selection, extraction, filtering, ordering and display easy to trace without changing public Kotlin signatures, output or error precedence.

## Flow

CLI list and Gradle listWorkCards supply selection and configured fields. Core recognizes filenames, selects matching cards, orders by actual values and fills missing text for display.

## Constraints and acceptance evidence

Preserve exact decimal comparisons, leading zeros, overflow behavior, filtered-out cards, ties, unknown dates and missing display text. Keep existing JVM file facade methods and overloads. Compare shared reports on both platforms and TestKit.

## Outcome

Listing and next-ID suggestion share a single filename parser. Listing evaluates the filter field once per candidate and fills display defaults after ordering.

## Component map

- [CLI list](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt#L42) and [Gradle listWorkCards](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt#L62) call [listWorkCards](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt#L83), which validates fields before traversing the selected locations in active-first order.
- [WorkCardFileName](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardFileName.kt) preserves prefix spelling and digits. [NextWorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCard.kt) checks the prefix before conversion. Lookup keeps its own case-insensitive matching and ambiguity rules.
- [ListingFields](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListingFields.kt) returns a selected card only after matching the raw filter value. Only then does listing resolve the path, convert digits, read the title and collect other fields. [CompletionOrder](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CompletionOrder.kt) receives present values. Listing adds defaults in configured order before the adapters call toText.

## Test walkthrough

- [allListsBothDirectoriesAndDuplicateIds](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt#L81) checks the full report, including active before archived for tied IDs. [findsMaximumAcrossConfiguredLocations and overflowFails](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCardTestSpec.kt#L22) check padded digits, unrelated oversized IDs and the matching Int limit.
- [filterUsesExactExtractedValueAndExcludesMissing](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt#L198) distinguishes an actual value from identical missing text and rejects a case mismatch with oversized digits. [inclusiveLowerBoundDistinguishesNegativeFractions](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt#L167) excludes a value just below the threshold.
- [newestDatesFirstWithUnknownCompletionsLast](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt#L93) checks numeric ties and keeps a future fallback unknown. [fieldsAppearInConfiguredOrderWithMarkdownEscaped](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt#L314) compares the rendered report.

## Execution log

- [TOOL-112](TOOL-112-review-work-cards.md) traced repeated parsing and the ordering dependency on absent values.
- Moving number conversion before filtering temporarily made the shared core test fail with NumberFormatException. Restoring conversion after selection passed the shared JVM, Node.js and TestKit scenarios.
- Whole-change review checked the rejection path and field reuse in source. Unique configured names identify the cached value independently of object identity. Public javap output for ListWorkCardsKt, WorkCardFilter and NextWorkCardKt matched the baseline.
