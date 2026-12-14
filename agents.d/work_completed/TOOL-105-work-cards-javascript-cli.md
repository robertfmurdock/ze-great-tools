# TOOL-105 — Add JavaScript support to the Work Cards CLI

**Work card protocol: 5**

## Goal

Make the Work Cards CLI runnable on Node.js with the same observable behavior as its JVM version, while supporting the JVM CLI and Gradle plugin from the same core. Provide a locally installable JavaScript package; public release channels remain the responsibility of [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md).

## Flow

1. A user installs the locally built JavaScript package and runs `work-cards` from a workspace, passing commands, options, and optional `.work-cards` settings just as with the JVM CLI.
2. The CLI reads settings and passes the request to the shared Work Cards core. The core reads and searches the workspace and returns results or errors; the CLI writes the same reports, diagnostics, and exit statuses as the JVM version. The Gradle plugin continues to call the JVM core.
3. The CLI builds its JVM distribution with `installJvmDist` and its private Node tarball with `jsCliTar`. Both targets consume the core through a multiplatform dependency.

## Constraints and acceptance evidence

- Support the full existing CLI surface, including `explain`, `references`, `list`, `next`, settings and option precedence, custom directories and fields, and their documented errors. Preserve the JVM and Gradle behavior used by this repository. Use the same publication convention as the other multiplatform tools. Account for commands added before this card is delivered.
- Replace or isolate JVM-specific filesystem and numeric operations in the core and CLI with behavior available on Node.js. Preserve path, encoding, symlink traversal, and large numeric ID behavior; define and document any unavoidable platform differences rather than silently changing results.
- Exercise shared core behavior on JVM and Node, and test the installed JavaScript CLI against real workspace fixtures, including settings, output, exit status, malformed input, missing files, symlinks, and large IDs. Verify representative JVM CLI and Gradle plugin paths still work. Run the repository check.
- Build and install the package as a consumer would and run it without Java or Gradle on the execution path. Inspect its contents and verify the executable and help work. This establishes local usability, not published availability; coordinate publication with TOOL-86 without making that card a prerequisite.

## Outcome

The core, CLI and shared specifications now target JVM and Node.js. The [local installation instructions](../../command-line-tools/work-cards-cli/README.md#install-a-local-nodejs-build) cover the private tarball. TOOL-86 shipped the JVM release wiring separately. A public npm name and distribution channel remain unapproved.

## Execution log

- 2026-12-11: Created after reviewing native CLI feasibility revealed that Work Cards currently targets only the JVM. The requested outcome is Node.js support; native executables are outside this card.
- 2026-12-13: Kept the JVM modules and their published coordinates. The Node build shares their main sources directly so it can build without introducing a new Maven publication or the npm convention's automatic publish task. Documented regex dialect differences and supported the existing leading `(?i)` convention.
- 2026-12-13: Review reproduced an outside example read on both platforms. Tests had covered lexical parent traversal but missed a symlink exposed by collapsing a missing parent. The shared containment check now resolves the resulting path again.

- 2026-12-13: Reopened at maintainer request. JVM-hosted CLI checks covered package behavior but the shared specs and direct core tests did not compile for JS. Replace cross-module source inclusion with multiplatform dependencies.
- 2026-12-13: The maintainer confirmed there are no external library consumers. Use the standard KMP coordinates and tasks. Keep the JVM ZIP and checksum consumed by the root release. The Gradle plugin uses the JVM file type directly in all five tasks.

## Component map and test walkthrough

1. **Installation.** The [CLI build](../../command-line-tools/work-cards-cli/build.gradle.kts) builds both distributions. Its `jvmTest` and `jsNodeTest` run the same [CLI scenarios](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCliTest.kt) through [ProcessBuilder](../../command-line-tools/work-cards-cli/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.jvm.kt) and [Node child processes](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.js.kt). `workspaceOptionLooksOutsideWorkingDirectory` requires the exact report, status and empty stderr. `missingCardFailsOnStderrWithNonzeroExit` checks the failure channels. Installed the tarball offline with only Node on PATH for execution. Help worked and the ART-7 report matched the extracted JVM ZIP. Verified the ZIP checksum.
2. **Commands and settings.** [Main](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Main.kt) uses the existing CLI argument adapter and dispatches all five commands. [fieldOptionsReplaceSettingsFileFields and malformedPatternReportsAnOptionError](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) distinguish flags from settings and require an option diagnostic for invalid patterns.
3. **Core and filesystem.** The [common filesystem contract](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt) uses [Node filesystem operations](../../tools/work-cards-core/src/jsMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt) and [java.io.File on JVM](../../tools/work-cards-core/src/jvmMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.jvm.kt). The [shared test module](../../tools-tests/work-cards-test/build.gradle.kts) supplies six specification interfaces in commonMain and exercises the core directly in commonTest. [selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) checks section lines and outgoing links through core, CLI and Gradle. [searchesRealMarkdownButSkipsLinkedFilesAndDirectories](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesCliTest.kt) requires exactly one UTF-8 path and line number. [rejectsOutsideExampleAfterResolvingMissingParent](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardExampleCliTest.kt) requires empty stdout and status 1. [oversizedCardNumberReportsTheFullInput](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) checks the decimal diagnostic. [overflowFails](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCardTestSpec.kt) guards the next-ID limit.

## Verification and review

At 1.99.1 the release dry run selected the [core](../../tools/work-cards-core/build.gradle.kts) KMP, JVM and JS publications and the JVM ZIP checksum. No npm publish task ran or appeared in the graph. An isolated local Maven install with signing optional allowed a separate Gradle consumer to run the plugin with both Gradle metadata and POM-only resolution. A separate KMP consumer compiled common code against `work-cards-core` for both targets and printed the expected section on Node. No external publication was attempted.

Whole-change review covered Testmints assertions, Gradle wiring, source boundaries, documentation and compatibility. The initial independent review prompted the containment fix and explicit npm prefix. The migration review flagged old task names. Removed the compatibility alias and updated the instructions per maintainer guidance. Both reviews took under a minute each, token usage unavailable. Local execution used macOS and Node 26. IDEA inspection and formatting timed out, so the README edits were reviewed manually. Gradle checks local Markdown links.
