# TOOL-113 — Preserve parentheses in Work Cards link destinations

**Work card protocol: 5**

## Goal

Make the reference reports understand angle-bracket destinations with parentheses emitted by list. Preserve existing bare links, fragments and the documented limits on spaces and titles.

## Flow

Save the Markdown from `work-cards list` in README.md. Run `work-cards references ART-1` or `findWorkCardReferences --card=ART-1` before moving the card. Both should name the README line and complete target. Explain a referring card to see the complete outgoing target too.

## Constraints and acceptance evidence

Extend the incoming and explain shared specs with a parenthesized filename and anchor. Expect exact targets and line numbers across core, both packaged CLIs and TestKit. Retain current root-relative incoming and workspace-contained outgoing behavior.

## Defect escape

Listing tests check wrapping in isolation. The readers used the first closing parenthesis even inside angle brackets. The fix extends `findsLinksAcrossWorkspaceIncludingPreviousLocation` with the exact link shape list emits.

## Outcome

Both reports preserve parenthesized targets and fragments across core, packaged CLIs and TestKit.

## Execution log

- [TOOL-112](TOOL-112-review-work-cards.md) reproduced missing incoming references on JVM and Node and truncated outgoing paths on JVM.
- The original incoming reader returned an empty report. Explain stopped at the inner closing parenthesis. Both now use one destination matcher.
- Whole-change review traced both readers and their adapters. Testmints review retained the bare link and ordinary bracketed link alongside the new explain target. No adapter changes were needed.

## Component map

- [List](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt#L193) wraps paths containing parentheses in angle brackets. The new [linkDestinations](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/MarkdownLinks.kt#L5) reads through the closing angle bracket or stops at the first closing parenthesis for bare links. Both forms exclude whitespace.
- [Incoming references](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferences.kt#L35) resolves relative and workspace-root paths against both possible card locations. [Explain](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt#L33) resolves relative paths within the workspace. Both retain fragments and source lines.

## Test walkthrough

The packaged JVM and Node CLIs, Gradle TestKit tasks and direct JVM and JS core adapters run the same report comparisons.

- [findsLinksAcrossWorkspaceIncludingPreviousLocation](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesTestSpec.kt#L34) uses the link shape from list in README.md and checks the previous path plus relative and root links to the archived card, including line numbers and fragments.
- [activeCardReportNumbersLinesAndListsLocalReferences](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt#L143) checks three links on one line including `notes(v2).md#goal` and excludes external, absolute, escaping and fragment-only links.
