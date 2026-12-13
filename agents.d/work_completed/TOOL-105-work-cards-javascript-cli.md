# TOOL-105 — Add JavaScript support to the Work Cards CLI

**Work card protocol: 5**

## Goal

Make the Work Cards CLI runnable on Node.js with the same observable behavior as its JVM version, while preserving the JVM CLI, shared core API, and Gradle plugin. Provide a locally installable JavaScript package; public release channels remain the responsibility of [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md).

## Flow

1. A user installs the locally built JavaScript package and runs `work-cards` from a workspace, passing commands, options, and optional `.work-cards` settings just as with the JVM CLI.
2. The CLI reads settings and passes the request to the shared Work Cards core. The core reads and searches the workspace and returns results or errors; the CLI writes the same reports, diagnostics, and exit statuses as the JVM version. The Gradle plugin continues to call the JVM core.
3. The JVM distribution remains available through `installDist`. The Node build compiles the same Kotlin commands and core with Node filesystem and argument adapters.

## Constraints and acceptance evidence

- Support the full existing CLI surface, including `explain`, `references`, `list`, `next`, settings and option precedence, custom directories and fields, and their documented errors. Preserve existing JVM and Gradle behavior and public core compatibility. Account for commands added before this card is delivered.
- Replace or isolate JVM-specific filesystem and numeric operations in the core and CLI with behavior available on Node.js. Preserve path, encoding, symlink traversal, and large numeric ID behavior; define and document any unavoidable platform differences rather than silently changing results.
- Exercise shared core behavior on JVM and Node, and test the installed JavaScript CLI against real workspace fixtures, including settings, output, exit status, malformed input, missing files, symlinks, and large IDs. Verify representative JVM CLI and Gradle plugin paths still work. Run the repository check.
- Build and install the package as a consumer would and run it without Java or Gradle on the execution path. Inspect its contents and verify the executable and help work. This establishes local usability, not published availability; coordinate publication with TOOL-86 without making that card a prerequisite.

## Outcome

The [local installation instructions](../../command-line-tools/work-cards-cli/README.md#install-a-local-nodejs-build) cover the private tarball. TOOL-86 shipped the JVM release wiring separately. A public npm name and distribution channel remain unapproved.

## Execution log

- 2026-12-11: Created after reviewing native CLI feasibility revealed that Work Cards currently targets only the JVM. The requested outcome is Node.js support; native executables are outside this card.
- 2026-12-13: Kept the JVM modules and their published coordinates. The Node build shares their main sources directly so it can build without introducing a new Maven publication or the npm convention's automatic publish task. Documented regex dialect differences and supported the existing leading `(?i)` convention.
- 2026-12-13: Review reproduced an outside example read on both platforms. Tests had covered lexical parent traversal but missed a symlink exposed by collapsing a missing parent. The shared containment check now resolves the resulting path again.

## Component map and test walkthrough

1. **Installation.** [jsCliTar](../../command-line-tools/work-cards-node/build.gradle.kts) packages the production JavaScript, executable, private manifest, license and README. [installedNodeTest](../../command-line-tools/work-cards-cli/build.gradle.kts) installs that artifact offline and runs the same workspace suite as the JVM installation. Inspected the archive and independently ran help, explain, references and next with only Node on PATH. The stable release dry run at 1.99.0 selected the existing JVM ZIP and Central publication with no Node publish task. Verified the ZIP digest and core POM locally.
2. **Commands and settings.** [Main](../../command-line-tools/work-cards-cli/src/main/kotlin/com/zegreatrob/tools/workcards/cli/Main.kt) dispatches all five commands. [fieldOptionsReplaceSettingsFileFields and malformedPatternReportsAnOptionError](../../command-line-tools/work-cards-cli/src/test/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) distinguish flag values from settings and require an option diagnostic for invalid regex syntax.
3. **Core and filesystem.** [Node files](../../command-line-tools/work-cards-node/src/jsMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt) implement the operations supplied by [java.io.File on JVM](../../tools/work-cards-core/src/jvmMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt). [searchesRealMarkdownButSkipsLinkedFilesAndDirectories](../../command-line-tools/work-cards-cli/src/test/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesCliTest.kt) requires exactly one UTF-8 path and line number. [rejectsOutsideExampleAfterResolvingMissingParent](../../command-line-tools/work-cards-cli/src/test/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardExampleCliTest.kt) requires empty stdout and status 1. [oversizedCardNumberReportsTheFullInput](../../command-line-tools/work-cards-cli/src/test/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) checks the complete decimal diagnostic. [overflowFails](../../tools-tests/work-cards-test/src/main/kotlin/com/zegreatrob/tools/workcards/NextWorkCardTestSpec.kt) guards the next-ID limit. The [section spec](../../tools-tests/work-cards-test/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) checks nested lines and local links in `selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences` through both launchers, core and Gradle.

Whole-change review covered Testmints assertions, Gradle artifact wiring, compatibility and documentation. A focused independent review (under a minute, token usage unavailable) prompted the containment fix and explicit npm install prefix. The repository check passed. Local evidence covers macOS and Node 26. No remote publication was attempted.

Markdown link verification passed. IDEA formatting and inspection timed out after reconnecting, so the README changes were reviewed manually.
