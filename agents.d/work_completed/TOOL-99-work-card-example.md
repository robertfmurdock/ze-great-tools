# TOOL-99 — Show a repository's example work card

**Work card protocol: 5**

## Goal

Let a caller request an example of the current repository's work card structure, including how to find its governing process. Keep the mechanism useful for repositories with different processes and avoid treating this repository's process as a universal schema.

## Flow and component map

1. The [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Example.kt) accepts `work-cards example`. The existing settings source reads `exampleFile` from the selected workspace's [.work-cards](../../.work-cards) unless `--example-file` overrides it.
2. The [plugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers [showWorkCardExample](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardExampleTask.kt) with the project directory and the extension's optional `exampleFile` provider. The [root build](../../build.gradle.kts) selects the same [example](../context/WORK_CARD_EXAMPLE.md) as the CLI.
3. Both call [workCardExample](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardExample.kt). Core checks configuration and workspace containment, reads the file and removes a final line ending for console output. Adapters print the result or report the shared diagnostic. The example links to the [protocol](../context/WORK_CHECKLIST.md). No headings or card directories are required.

## Outcome

Delivered a repository-selected example through core and both adapters. The task and installed CLI matched the example file in this checkout. Gradle reused the configuration cache. Publication remains separate.

## Execution log

- 2026-12-11: Split from TOOL-94 to make repository examples independently deliverable. The maintainer requested a simple example of the known card structure while keeping tool and repository process distinct.
- 2026-12-13: Chose explicit `exampleFile` in both adapters. A conventional path saves configuration but silently selects a file by location. Inferring from a live card risks stale or unusual structure. Keep a worked example beside the protocol, link to it, and review both together when it changes. This costs a path in each consumer and manual upkeep, while allowing arbitrary layouts.

- 2026-12-13: Whole-change review covered Testmints, core path handling, lazy Gradle wiring, and both READMEs. Strengthened the CLI settings test by running outside the workspace. IDEA inspections found no README problems. The repository link check covers the worked example and archived references.

## Test walkthrough

- CLI: [WorkCardExampleCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardExampleCliTest.kt) exercises the installed launcher from another directory and checks exit status and streams. `flagOverridesSettingsInSelectedWorkspace` selects a different file with the flag and expects only its content.
- Gradle: [WorkCardExampleFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardExampleFunctionalTest.kt) applies the plugin in a temporary project and distinguishes task success from failure.
- Core: [WorkCardExampleCoreTest](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/WorkCardExampleCoreTest.kt) calls the function directly. All three run the [shared spec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardExampleTestSpec.kt). `showsRepositoryExampleWithoutReinterpretingItsStructure` compares a custom ticket including frontmatter and a process link. `explainsHowToConfigureAnExample`, `namesUnreadableExample`, and `rejectsPathsOutsideWorkspace` distinguish absent configuration, a missing file, and traversal by their diagnostics.
