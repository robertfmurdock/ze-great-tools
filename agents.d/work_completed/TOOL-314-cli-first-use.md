# TOOL-314 — Give agents a short reproducible first read with each CLI

**Work card protocol: 8**

## Goal

Let a cold agent obtain one useful answer without permanent installation, a settings rewrite or a tour of the documentation. Keep supported installation paths.

## Flow

Start with an installed project command. When absent, show a version-pinned scoped npm invocation and the existing distribution alternative with runtime prerequisites. From top-level help reach one read-only query for a card section, contribution window or version decision. Explain stdout, file output, diagnostics and the next step on failure.

## Constraints and acceptance evidence

- Verify examples using normal packaged CLI checks with an explicit version. Show how to detect a stale local launcher, unsupported runtime and absent project settings. Do not silently fetch or replace project dependencies, create tags or write settings. Distinguish package retrieval from running an installed command.
- Compare steps and help output before and after. Separate startup time from query work wherever timings exist. No native distribution dependency or new runtime promise.

## Outcome

Each [Work Cards](../../command-line-tools/work-cards-cli/README.md), [Digger](../../command-line-tools/digger-cli/README.md) and [Tagger](../../command-line-tools/tagger-cli/README.md) guide opens with local launcher checks and one pinned alternative. Root help now shows a read-only command before any mutation or installation.

## Component map and test walkthrough

- [WorkCardsCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCliTest.kt) `helpShowsHowToReadOneSectionInAnotherWorkspace` exercises the root command in-process. The old generic sentence lacked the section and workspace example. JVM time 182 ms in the focused run. Existing packaged coverage exercises `workspaceOptionLooksOutsideWorkingDirectory`.
- [DiggerTest](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/DiggerTest.kt) `rootHelpRendersMarkdownWithoutRawMarkers` now checks the rendered current-window command in place of a build-script heading. The previous placeholder path failed it. [TaggerTest](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerTest.kt) `helpTextGuidesAutomationToJsonFormat` requires the full read-only query. The original standalone flag was insufficient. Both reuse existing launches (43 and 11 ms on JVM). The build-script example and first-screen test remain.
- Ran each scoped npm 5.29.0 example in this checkout with a temporary npm cache. Work Cards returned TOOL-317’s Goal with original lines, Tagger returned a dirty snapshot, and Digger returned one pending commit. Without SSH access Digger gave `TAG_AUTHENTICATION_FAILED`. Normal SSH access passed with verification enabled. The locally generated Node launchers also rendered the new help, exported each skill and answered the same requests. These observations combine startup and command work. No speedup claim.

**Independent review** — Not reviewed. A stale local launcher could mask an accidental global dependency. Explicit project-relative executables and scoped version pins avoid relying on a global command. Version mismatch guidance is manual.

## Execution log

- 2026-12-28 — The Dashboard example rejected a documented sort because the local installation differed from the lockfile. Native release work remains with [TOOL-132](../work/TOOL-132-publish-native-macos-clis.md).
- 2026-12-28 — Retained the build-script cue after the Tagger help test caught its omission. Focused Tagger JVM tests passed on rerun.
