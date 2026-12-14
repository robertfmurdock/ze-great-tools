# TOOL-96 — Find incoming work card references

**Work card protocol: 5**

## Goal

Let a caller find references to a work card, with source locations that support investigation and updating links when the card moves. Report references without assigning dependency semantics to them.

## Flow

1. A caller selects a workspace and ID through the core, `work-cards references`, or `findWorkCardReferences`. Existing lookup resolves the selected card or reports a malformed, missing, or ambiguous ID.
2. The shared scan searches workspace Markdown and both configured card directories for supported links to the selected filename in either location. It reports each source line and normalized target with its anchor. The [plugin guide](../../tools/work-cards-plugin/README.md) documents exclusions and the same-filename move workflow.

## Constraints and acceptance evidence

- Decide and document the search scope beyond cards, handling of relative links and anchors, missing or ambiguous cards, and how a caller finds links to update around an archive or reopen move. Exercise representative cases and empty results; make scope limits visible.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md); preserve existing explain behavior.
- This card can proceed independently of the [cross-feature design review](../work_completed/TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

Design review: Resolve the selected ID with existing lookup first, then compare normalized workspace-relative paths while retaining source path, line and anchor. Existing outgoing extraction only recognizes a subset of inline relative links, excludes root-relative and anchor-only links, and scans one card; reuse it only within its stated limits. Define broader syntax, scope and exclusions explicitly; an empty result cannot prove all repository references were found. For moves, search before moving and use the reported old target to update links; decide how to support a search after the old path no longer resolves.

## Outcome

Incoming reference discovery is available through all three interfaces. Search results are intentionally bounded: link-shaped text in code can be reported and unrecognized link forms or excluded directories need a separate search.

## Closeout review

**Component map.** The [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/References.kt) and [Gradle task](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/FindWorkCardReferencesTask.kt) resolve an ID with [existing lookup](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt), then pass the found card and layout to the [shared scan and report](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferences.kt). The scan matches normalized paths against both configured locations and returns source, line, and target; neither adapter assigns dependency semantics.

**Test walkthrough.** [The shared spec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesTestSpec.kt) runs through the [core](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesCoreTest.kt), [CLI flags](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesCliTest.kt), [CLI settings](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesSettingsFileCliTest.kt), and [Gradle](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesFunctionalTest.kt). It checks relative and root paths, anchors, active and archived sources, a previous location, hidden configured card directories, exclusions, empty results, and lookup errors. [Gradle functional coverage](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) also checks configuration-cache reuse. Existing explain tests preserve the original report.

The main-session Testmints and production review removed duplicate adapter tests and checked assertions against the shared contract; the Gradle task uses lazy registration, task properties, and a console-only untracked action. No separate independent review was needed for this bounded addition. IDEA reported only pre-existing warnings for an example link inside a code block.

## Execution log

- 2026-12-11: Split from TOOL-94 to make incoming-reference discovery independently deliverable.
- 2026-12-11: Started an uncommitted core and CLI prototype. The initial CLI test demonstrated the missing command and now passes; the implementation is incomplete and its current inline-link search needs a scope decision. `explainWorkCard` provided the card and its outgoing references for this walkthrough.
- 2026-12-11: Chose a bounded text scan and the same filename in both configured directories to find links after a move without another option. The shared spec exercises the core and both adapters; `findWorkCardReferences` identified the three incoming links updated for this archive.
