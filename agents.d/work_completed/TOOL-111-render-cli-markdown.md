# TOOL-111 — Render Markdown in the terminal

**Work card protocol: 5**

## Goal

Make Work Cards readable in a terminal while keeping existing output for scripts. Tagger and Digger already render help and guides. Leave JSON, plain reports and installed files alone.

## Flow

1. Run work-cards list, explain, example or skill. A command's --format overrides format in .work-cards.
2. The CLI selects rendered or markdown, using stdout terminal detection for auto (default).
3. The core supplies the selected content. Render the original card section without line prefixes and retain context and local references. Preserve the numbered report in source mode.
4. The CLI prints through Mordant or emits the existing source.

## Constraints and acceptance evidence

Exercise packaged JVM and Node commands with captured stdout, settings and explicit flags. Inspect terminal output and redirected output separately. Check existing section, references, install and failure contracts with the full build.

## Outcome

Implemented all four commands in the JVM and Node CLI. See the [usage examples](../../command-line-tools/work-cards-cli/README.md#choose-an-output-format).

## Execution log

- 2026-12-15: Terminal presentation belongs to the CLI. The Gradle plugin keeps the original core overloads and source output. The CLI uses the existing Clikt Markdown catalog entry shared with Tagger and Digger.
- Inspecting forced rendering exposed duplicate paths when hyperlinks are unavailable. The list now emits a code span alone in that case. The regression test failed on the duplicate before the fix.
- Compared the packaged JVM and npm launchers on this card's Goal section. Both rendered a heading on a pseudo-terminal and retained numbered source through a pipe. Terminal detection is verified manually. No release was published.

## Closeout review

### Component map

1. [Commands and settings](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/SettingsFileSource.kt) use Clikt precedence. [Skill](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt) only accepts installation and replacement on the command line.
2. [Format selection](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/MarkdownOutput.kt) checks stdout in auto mode and supplies a renderer or leaves the source intact.
3. [Explain](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Explain.kt) passes the renderer to [the report](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardText.kt), which selects lines before formatting and keeps references outside the body. [List](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) asks [the list formatter](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) for links when the output can use them.
4. [Example](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Example.kt) and skill printing share the Markdown output helper. Installation passes source directly to the installer.

### Test walkthrough

1. [markdownFlagOverridesRenderedSetting](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardExampleCliTest.kt) checks exact source from the packaged command despite a conflicting setting.
2. [rendersListFromWorkspaceSettingsEvenWhenPiped](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) checks a rendered heading and a single readable path in captured stdout.
3. [rendersOnlySelectedSectionWithOriginalReferenceLocation](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ExplainWorkCardCliTest.kt) checks the heading, emphasis, excluded siblings, path and original reference position. [selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences and missingSectionNamesTheCardAndRequestedHeading](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) retain the source and failure contracts.
4. [rendersSkillToStdoutWithoutInstallingFromSettings](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsSkillCliTest.kt) checks command text survives rendering and an install setting cannot switch the command to installation.

Whole-change Testmints review strengthened the heading and duplicate-path assertions. Production and Gradle review kept rendering at the CLI boundary and reused the catalog without new build tasks. IDEA found no README issues.
