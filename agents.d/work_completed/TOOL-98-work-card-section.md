# TOOL-98 — Read a work card section

**Work card protocol: 5**

## Goal

Let a caller read a named section of a work card with enough location context for a walkthrough or handoff, without requiring a full-card report.

## Flow

### Component map

1. [CLI explain](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Explain.kt) accepts `--section` or the top-level `section` setting. [Gradle explainWorkCard](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTask.kt) accepts `--section`. Both pass the ID and optional name to the configured layout and surface core errors.
2. [Core explainWorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardText.kt) reuses [findWorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt). It selects one heading outside fenced code and uses the same 1-based range for lines and outgoing references. Omitting the selector preserves full-card `toText()`.

## Outcome and acceptance evidence

The [plugin](../../tools/work-cards-plugin/README.md) and [CLI](../../command-line-tools/work-cards-cli/README.md) document the interface. Selection matches a complete level 1–6 hash heading, ignoring case, outer space and optional closing hashes. It includes deeper headings through the next peer or ancestor boundary or EOF. Field extraction stays independent.

### Test walkthrough

- CLI and Gradle run the [shared explain spec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) through the packaged CLI (flags and settings) and Gradle TestKit. `selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences` checks the complete report with links before, inside and after the range. `activeCardReportNumbersLinesAndListsLocalReferences` retains full-card coverage.
- Core runs the same spec directly. `fencedHeadingsStayInTheSectionUntilTheParentLevelResumes` distinguishes a code sample from a duplicate and checks the higher-level boundary. `blankSectionCannotSelectAnEmptyHeading`, `missingSectionNamesTheCardAndRequestedHeading` and `ambiguousSectionReportsAllMatchingLinesAcrossLevels` require failures with actionable messages, including source lines for duplicates.

## Execution log

- 2026-12-11: Split from TOOL-94 to make section reads independently deliverable.
- 2026-12-13: Extended explain following [TOOL-94](TOOL-94-work-card-design-review.md). A section is a view of the original card, so lookup and incoming-reference callers keep the complete source. Verified Flow on this card through Gradle and recorded [dogfooding](../work-cards-dogfooding.md#reading-a-card).
- Whole-change review traced both adapters to the shared range and checked Testmints assertions against the observed failures. No extra parser dependency or build changes were needed. IDEA formatted and inspected both READMEs. Repository check includes Markdown links.
