# TOOL-83 — Work card CLI and Gradle plugin

**Work card protocol: 4**

## Goal

Make a work-card walkthrough start with one read-only command, whether the caller is using a standalone CLI or a Gradle build. Extract the repository's `explainWorkCard` task into shared work-card logic with CLI and project-plugin adapters. Keep `./gradlew explainWorkCard -Pcard=TOOLS-65 -q --console=plain` working here.

Support configurable card locations so other repositories can adopt the tool. Keep lookup and output formatting callable independently so future commands can reuse the same card data. The first release provides `explain` with text output. Additional commands and formats can follow when there is a caller for them. Publishing belongs to [TOOL-86](TOOL-86-publish-work-card-cli-and-plugin.md).

## Flow

1. The proposed CLI command `work-cards explain TOOLS-65` takes a card ID and uses the current directory as the workspace by default. The Gradle project plugin registers `explainWorkCard`, reads the ID from `-Pcard`, and uses the applying project's directory by default. Each adapter can pass configured card locations.
2. Shared work-card logic resolves the ID to a single Markdown file in the configured active and archived locations. It returns the canonical ID, status, workspace-relative path, numbered text, and local references with their originating card lines. It reports missing, malformed, and ambiguous IDs explicitly.
3. Both adapters use the same text formatter. The CLI reports errors on stderr with a nonzero exit status. Gradle reports them as task failures. Repository-specific guidance comes from this repository's configuration.

Use [Digger's core](../../tools/digger-core/build.gradle.kts), [CLI](../../command-line-tools/digger-cli/build.gradle.kts), [Gradle adapter](../../tools/digger-gradle/build.gradle.kts), and [project plugin](../../tools/digger-plugin/build.gradle.kts) as examples when choosing module boundaries. Keep filesystem access and formatting out of the argument parser and task wiring.

## Constraints and acceptance evidence

- Shared contract tests cover `TOOL-65` and `TOOLS-65`, exact ID matching, active and archived results, reference paths and anchors, configurable locations, and missing or duplicate matches. References come from the card. Recorded validation remains attributable to the card.
- Run the packaged CLI against a fixture checkout and apply the Gradle plugin in a TestKit fixture. Check that both produce the same report for the same card and diagnose a missing card through the caller's normal error channel. Run the Gradle fixture twice to verify configuration-cache reuse.
- Dogfood with [TOOL-65](../work_completed/TOOL-65-dashboard-test-summary-context.md) and a linked archived card. Confirm the existing Gradle command produces the walkthrough input without scheduling project build or test tasks.
- Publication is out of scope. [TOOL-86](TOOL-86-publish-work-card-cli-and-plugin.md) owns coordinates, channels, and release evidence. New modules must not add publication tasks to the existing release.

## Plan

1. Close out with the component map and test walkthrough.

## Execution Log

- `e4ef0b5d` established the root task as the compatibility baseline. TOOL-65 exposes the limit of link-based evidence because the card records implementation details in prose and supplies no local Markdown links.
- Moved publication to TOOL-86 at the maintainer's request so core commands can land first. This card completes when both adapters work from this repository.
- Slice 1 landed: [work-cards-core](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt) owns lookup and the text formatter, and [work-cards-plugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) (`com.zegreatrob.tools.work-cards`) replaces the root inline task. `TOOLS-` is now a configured alias for the canonical `TOOL` prefix, and the repository guidance line is root configuration. [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) holds exact-report contract scenarios shared by every adapter. Core and TestKit implementations pass it, and the plugin tests cover the missing `-Pcard` failure, configuration-cache reuse, and a task graph limited to `explainWorkCard`. The only output change from the baseline is that blank card lines no longer end with a trailing space. Neither module adds publication tasks.
- Slice 2 landed: the [work-cards CLI](../../command-line-tools/work-cards-cli/src/main/kotlin/com/zegreatrob/tools/workcards/cli/Explain.kt) is JVM-only for now; distribution formats belong to TOOL-86. Its spec implementation runs the `installDist` launcher from the fixture directory, so the CLI and TestKit adapters are held to the same exact report text. On this repository, `work-cards explain TOOLS-65 --id-alias TOOLS --guidance …` printed output identical to `./gradlew explainWorkCard -Pcard=TOOL-65`. `command-line-tools` now names its fingerprinted projects so the unpublished CLI does not change release fingerprints. Root `release --dry-run` with snapshot and stable versions schedules no work-cards publication or signing tasks. The [plugin README](../../tools/work-cards-plugin/README.md) and [CLI README](../../command-line-tools/work-cards-cli/README.md) document both entry points and the layout settings.
