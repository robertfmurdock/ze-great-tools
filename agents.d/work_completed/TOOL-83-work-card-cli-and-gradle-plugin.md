# TOOL-83 — Work card CLI and Gradle plugin

**Work card protocol: 4**

## Goal

Make a work-card walkthrough start with one read-only command, whether the caller is using a standalone CLI or a Gradle build. Extract the repository's `explainWorkCard` task into shared work-card logic with CLI and project-plugin adapters. Keep `./gradlew explainWorkCard -Pcard=TOOL-65 -q --console=plain` working here.

Support configurable card locations so other repositories can adopt the tool. Keep lookup and output formatting callable independently so future commands can reuse the same card data. The first release provides `explain` with text output. Additional commands and formats can follow when there is a caller for them. Publishing belongs to [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md).

## Flow

1. The CLI command `work-cards explain TOOL-65` takes a card ID and uses the current directory as the workspace by default. The Gradle project plugin registers `explainWorkCard`, reads the ID from `-Pcard`, and uses the applying project's directory by default. Each adapter can pass configured card locations.
2. Shared work-card logic resolves the ID to a single Markdown file in the configured active and archived locations. It returns the ID as the file names it, status, workspace-relative path, numbered text, and local references with their originating card lines. It reports missing, malformed, and ambiguous IDs explicitly.
3. Both adapters use the same text formatter. The CLI reports errors on stderr with a nonzero exit status. Gradle reports them as task failures.

Use [Digger's core](../../tools/digger-core/build.gradle.kts), [CLI](../../command-line-tools/digger-cli/build.gradle.kts), [Gradle adapter](../../tools/digger-gradle/build.gradle.kts), and [project plugin](../../tools/digger-plugin/build.gradle.kts) as examples when choosing module boundaries. Keep filesystem access and formatting out of the argument parser and task wiring.

## Constraints and acceptance evidence

- Shared contract tests cover case-insensitive lookup, exact ID matching, active and archived results, reference paths and anchors, configurable locations, and missing or duplicate matches. References come from the card. Recorded validation remains attributable to the card.
- Run the packaged CLI against a fixture checkout and apply the Gradle plugin in a TestKit fixture. Check that both produce the same report for the same card and diagnose a missing card through the caller's normal error channel. Run the Gradle fixture twice to verify configuration-cache reuse.
- Dogfood with [TOOL-65](../work_completed/TOOL-65-dashboard-test-summary-context.md) and a linked archived card. Confirm the existing Gradle command produces the walkthrough input without scheduling project build or test tasks.
- Publication is out of scope. [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md) owns coordinates, channels, and release evidence. New modules must not add publication tasks to the existing release.

## Outcome

`./gradlew explainWorkCard -Pcard=TOOL-65 -q --console=plain` now runs through the `com.zegreatrob.tools.work-cards` project plugin. `work-cards explain TOOL-65` prints the same report without Gradle. Both adapters read the active and archived card directories from caller configuration. The CLI also accepts `--workspace`. Publication continues in [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md).

### Component map

```
-Pcard ─▶ WorkCardsPlugin ─▶ ExplainWorkCardTask ─┐
                                                  ├─▶ WorkCardLayout.findWorkCard ─▶ WorkCard.toText
argv ──▶ WorkCards / Explain (clikt) ─────────────┘        └─ Failure.message ─▶ GradleException | stderr + exit 1
```

- [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) creates the `workCards` [extension](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsExtension.kt) with defaults from `WorkCardLayout` and registers `explainWorkCard`, wiring `-Pcard` and the extension values into [ExplainWorkCardTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTask.kt). The task is untracked and has no dependencies. It builds a `WorkCardLayout`, logs the report at quiet level, and throws `GradleException` for a missing `-Pcard` or a lookup failure.
- [Explain](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Explain.kt) under [WorkCards](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/WorkCards.kt) maps CLI options onto the same layout, echoes the report, and raises `CliktError` with status 1 on failure. The JVM `installDist` launcher is `work-cards`.
- [WorkCardLayout](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardLayout.kt) holds the workspace and the workspace-relative active and archived directories. [findWorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt) checks that the input is a prefix and a number. It matches `<ID>-*.md` in both directories without regard to case, takes the ID's spelling from the file name, reads the single match into a [WorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCard.kt) with its status, relative path, lines, and local references, or returns a [WorkCardLookup](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardLookup.kt) failure whose message names the problem. [toText](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardText.kt) is the only formatter.

### Test walkthrough

- Ordinary use is in the shared [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt). Each adapter supplies `configure` and `explain`. [ExplainWorkCardCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ExplainWorkCardCliTest.kt) runs the packaged launcher in the fixture directory, and [ExplainWorkCardFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardFunctionalTest.kt) runs TestKit against a generated build script. Each scenario asserts the exact report or a failure message, so both adapters must print identical text.
  - `activeCardReportNumbersLinesAndListsLocalReferences` checks the header, numbering, blank lines, reference anchors, and angle-bracket links. The same card has external, absolute, outside-workspace, and anchor-only links, and the report must leave them out.
  - `archivedCardWithoutLocalReferencesOmitsReferenceSection` checks the archived status and that a card without local links has no reference section.
  - `lookupIgnoresCaseAndReportsIdAsFileNamesIt` finds `Proj-65-card.md` from ` PROJ-65 ` and reports `Proj-65`. `inputWithoutPrefixAndNumberIsMalformed` rejects `65`.
  - `idMatchesWholeNumberOnly` has only a `TOOL-65` card, so `TOOL-6` must not match it. A temporary fault that dropped the `-` from the filename prefix failed only this scenario.
  - `cardInBothLocationsIsAmbiguous` and `missingCardNamesConfiguredLocations` cover the duplicate and missing failures. `configuredLayoutIsUsed` puts a decoy in the default directory and covers a custom layout and a non-`TOOL` prefix.
- [ExplainWorkCardCoreTest](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardCoreTest.kt) runs the same spec directly against the core.
- Adapter-specific checks:
  - [WorkCardsPluginFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) covers the missing `-Pcard` failure. A second `--configuration-cache` run reuses the entry and prints the same report, and with the `java` plugin applied only `:explainWorkCard` runs.
  - [WorkCardsCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCliTest.kt) shows that `--workspace` works from another directory. A failure exits 1 with the message on stderr and nothing on stdout.

### Closeout review

- The review covered `69f0c6d9..6408c3cc` and the closeout commit. It simplified the core spec adapter's layout mapping. The CLI and plugin each map their own configuration onto `WorkCardLayout`. That duplication is intentional because each adapter owns its configuration surface.
- Deliberate departures: the new modules are JVM-only and publish nothing. The CLI has no JS/npm target yet. `command-line-tools` lists its fingerprinted projects explicitly.
- Evidence gaps: no adopter outside this repository has run the tools yet. That begins with TOOL-86.

## Execution Log

- `e4ef0b5d` established the root task as the compatibility baseline. TOOL-65 exposes the limit of link-based evidence because the card records implementation details in prose and supplies no local Markdown links.
- Moved publication to TOOL-86 at the maintainer's request so core commands can land first. This card completes when both adapters work from this repository.
- Slice 1 landed: [work-cards-core](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt) owns lookup and the text formatter, and [work-cards-plugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) (`com.zegreatrob.tools.work-cards`) replaces the root inline task. `TOOLS-` is now a configured alias for the canonical `TOOL` prefix, and the repository guidance line is root configuration. [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) holds exact-report contract scenarios shared by every adapter. Core and TestKit implementations pass it, and the plugin tests cover the missing `-Pcard` failure, configuration-cache reuse, and a task graph limited to `explainWorkCard`. The only output change from the baseline is that blank card lines no longer end with a trailing space. Neither module adds publication tasks.
- Slice 2 landed: the [work-cards CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Explain.kt) is JVM-only for now; distribution formats belong to TOOL-86. Its spec implementation runs the `installDist` launcher from the fixture directory, so the CLI and TestKit adapters are held to the same exact report text. On this repository, `work-cards explain TOOLS-65 --id-alias TOOLS --guidance …` printed output identical to `./gradlew explainWorkCard -Pcard=TOOL-65`. `command-line-tools` now names its fingerprinted projects so the unpublished CLI does not change release fingerprints. Root `release --dry-run` with snapshot and stable versions schedules no work-cards publication or signing tasks. The [plugin README](../../tools/work-cards-plugin/README.md) and [CLI README](../../command-line-tools/work-cards-cli/README.md) document both entry points and the layout settings.
- Closed after the closeout review. Publication and any further commands or formats continue in follow-up cards.
- Reopened at the maintainer's direction to start bare-bones. Removed the configurable ID prefix, `TOOLS` aliases, and the leading-zero rule, none of which a caller needed. Any `<prefix>-<number>` input now matches `<ID>-*.md` without regard to case, and the file name supplies the reported spelling. `TOOLS-65` input is no longer accepted. The configuration is now the workspace, active and archived directories, and guidance. Root `explainWorkCard -Pcard=TOOL-65` output is unchanged. Re-closed with the outcome, component map, and walkthrough refreshed.
- Also removed the trailing "Repo guidance" line and its `guidance` setting, which repeated `AGENTS.md` instead of explaining the card, and dropped the Gradle `workspace` setting, which no caller set. The plugin uses the applying project directory. Every remaining setting has a caller and a test.
