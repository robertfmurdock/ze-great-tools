# TOOL-107 — Review the work card experience before publication

**Work card protocol: 5**

## Goal

Give people and agents a coherent, welcoming tool for reading work in Git. Check the current design against its intent, remove awkwardness before ordinary support begins, and give [publication](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md) a concrete readiness decision. Do not publish.

## Flow

1. A newcomer finds the tool, chooses the installed CLI or Gradle, and discovers what to try first.
2. A contributor surveys work, reads a card and its links, checks incoming references, and finds an example and next ID. A second workspace tests whether another process fits.
3. A maintainer traces settings and errors to core and checks that the two interfaces teach the same concepts.

## Constraints and acceptance evidence

- Compare the [design review](../work_completed/TOOL-94-work-card-design-review.md), [tool design](../context/TOOL_DESIGN.md), and [usage log](../work-cards-dogfooding.md) with actual help, output, documentation and implementation.
- Look for consistent terms, useful defaults, honest limits, readable reports, and calm, actionable recovery. Judge tone by whether someone can succeed without knowing this repository's process.
- Fix concrete friction, validate changed contracts, and distinguish release blockers from optional enhancements. Preserve existing commands and keep publication mechanics with TOOL-86.

## Outcome

**Ready to plan publication of the current JVM CLI and Gradle plugin.** No remaining blocker in the reviewed user journeys. Keep the five commands, read-only scope, repository-owned settings, and Markdown reports. The only successful report change is an explicit second line for an empty incoming-link search. Consumers should treat that line as a result message, not a link.

[TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md) still owns coordination of public names and channels, release wiring, installation and hosted evidence. Decide which pending capabilities belong in the first release there. Numeric comparisons and completion ordering are separate enhancements. This review did not test a published package, another runtime, or adoption by first-time users.

## Execution log

- 2026-12-13: Opened at the maintainer's request ahead of publication and routine support.
- 2026-12-13: The project index omitted Work Cards. Both guides described one command, and the Gradle opening examples included a filter that needs extra configuration. Replaced them with tested starting points and moved filtering beside field setup.
- 2026-12-13: The five CLI commands had drifted in how they explained workspace settings. Shared their option definitions. Kept command-specific options local so the example still needs no card directories.
- 2026-12-13: Missing options exposed implementation details. A Gradle user was told to change the plugin, and a CLI typo prompted Kotlin serializer advice. Added concrete recovery examples. A second pass restored the unknown key name alongside the corrected JSON.
- 2026-12-13: The empty reference report looked unfinished. Core now reports no matching Markdown links without claiming exhaustive coverage.

## Walkthrough and closeout review

1. **Discover.** The [index](../../README.md#work-cards) leads to [CLI](../../command-line-tools/work-cards-cli/README.md) and [Gradle](../../tools/work-cards-plugin/README.md) walkthroughs. [WorkspaceOptions](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/WorkspaceOptions.kt) supplies defaults. [referencesHelpLocatesSettingsAndDefaultDirectories](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCliTest.kt) checks the previously terse help.
2. **Read and navigate.** Compared installed CLI and quiet Gradle output for active and archived lists, TOOL-65 in full and by Goal, incoming links, example and next ID. All seven matched exactly. In a temporary workspace, the CLI listed ART-6 and ART-7 under `notes/done` and `notes/now`, filtered by owner, read Next, traced a link in both directions, printed a custom example and suggested ART-8. [IncomingReferenceReport](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferences.kt) owns the empty message. [emptyReportNamesCardAndDescribesSearchResult](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesTestSpec.kt) includes excluded links. A successful scan still covers only the [documented syntax and locations](../../tools/work-cards-plugin/README.md#incoming-links).
3. **Recover and maintain.** [FieldOption](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/FieldOption.kt) owns JSON errors. [invalidFieldJsonShowsAUsableExample](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) checks the typo, correction, streams and exit. [NextWorkCardTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/NextWorkCardTask.kt) handles omitted input, checked by [missingPrefixExplainsHowToRequestAnId](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt). Both adapters pass an omitted fallback to [WorkCardField.from](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardField.kt). [missingDisplayTextIdentifiesTheFieldAndHowToCompleteIt](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) checks the same recovery across core, flags, settings and TestKit.

**Whole-change review.** Testmints review moved core field construction into exercise so configuration errors reach the assertion. Code style and Gradle review kept task properties lazy and rules in core. The two section operations deliberately differ. Reading a heading supports multiple levels, while extracting a configured value matches an exact second-level heading. The guide explains both. IDEA formatting and inspections covered the three READMEs. Local links are covered by the repository check.
