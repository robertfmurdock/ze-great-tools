# TOOL-83 — Work card CLI and Gradle plugin

**Work card protocol: 4**

## Goal

Make a work-card walkthrough start with one read-only command, whether the caller is using a standalone CLI or a Gradle build. Extract the repository's `explainWorkCard` task into shared work-card logic with CLI and project-plugin adapters. Keep `./gradlew explainWorkCard -Pcard=TOOLS-65 -q --console=plain` working here.

Support configurable card locations so other repositories can adopt the tool. Keep lookup and output formatting callable independently so future commands can reuse the same card data. The first release provides `explain` with text output. Additional commands and formats can follow when there is a caller for them.

## Flow

1. The proposed CLI command `work-cards explain TOOLS-65` takes a card ID and uses the current directory as the workspace by default. The Gradle project plugin registers `explainWorkCard`, reads the ID from `-Pcard`, and uses the applying project's directory by default. Each adapter can pass configured card locations.
2. Shared work-card logic resolves the ID to a single Markdown file in the configured active and archived locations. It returns the canonical ID, status, workspace-relative path, numbered text, and local references with their originating card lines. It reports missing, malformed, and ambiguous IDs explicitly.
3. Both adapters use the same text formatter. The CLI reports errors on stderr with a nonzero exit status. Gradle reports them as task failures. Repository-specific guidance comes from this repository's configuration.

Use [Digger's core](../../tools/digger-core/build.gradle.kts), [CLI](../../command-line-tools/digger-cli/build.gradle.kts), [Gradle adapter](../../tools/digger-gradle/build.gradle.kts), and [project plugin](../../tools/digger-plugin/build.gradle.kts) as examples when choosing module boundaries. Keep filesystem access and formatting out of the argument parser and task wiring.

## Constraints and acceptance evidence

- Shared contract tests cover `TOOL-65` and `TOOLS-65`, exact ID matching, active and archived results, reference paths and anchors, configurable locations, and missing or duplicate matches. References come from the card. Recorded validation remains attributable to the card.
- Run the packaged CLI against a fixture checkout and apply the Gradle plugin in a TestKit fixture. Check that both produce the same report for the same card and diagnose a missing card through the caller's normal error channel. Run the Gradle fixture twice to verify configuration-cache reuse.
- Dogfood with [TOOL-65](../work_completed/TOOL-65-dashboard-test-summary-context.md) and a linked archived card. Confirm the existing Gradle command produces the walkthrough input without scheduling project build or test tasks.
- Confirm package names and publication channels before fixing public coordinates. For public distribution, run the repository's existing release checks for the selected channels, including stable and snapshot task graphs and the plugin marker and implementation POMs. Hosted availability is verified by the maintainer after a normal release. Local packaging and a dry run establish package contents and task selection.

## Plan

1. Extract and test the shared lookup and formatter. Apply the project plugin in this repository and remove the inline task in the same slice so existing callers keep their entry point. The implementing contributor owns this slice next.
2. Add the standalone CLI, its packaged entry point, and cross-adapter checks. Document both entry points and the settings needed for a different card layout.
3. Wire the agreed distribution channels into the existing release workflow and verify the release evidence above.

## Execution Log

- `e4ef0b5d` established the root task as the compatibility baseline. TOOL-65 exposes the limit of link-based evidence because the card records implementation details in prose and supplies no local Markdown links.
