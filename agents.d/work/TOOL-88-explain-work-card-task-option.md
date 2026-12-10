# TOOL-88 — Take the explained card as a task option

**Work card protocol: 4**

## Goal

Make `explainWorkCard` take its card ID as a task option, `./gradlew explainWorkCard --card=TOOL-65`, instead of the `-Pcard` project property. This follows the [Gradle playbook](../context/GRADLE_PLAYBOOK.md) rule that per-run task arguments are `@Option` task options. The option belongs to this one task, `help --task explainWorkCard` documents it, and it uses the same flag spelling as the status option from [TOOL-87](../work_completed/TOOL-87-list-work-cards.md).

Remove `-Pcard` without a deprecation period. The plugin hasn't been published ([TOOL-86](TOOL-86-publish-work-card-cli-and-plugin.md)), so its only callers are this repository's guidance and tests, and they change in the same commit. Keeping both would leave a setting that no caller uses. Leave archived cards that mention `-Pcard` as they are, since they're snapshots. Land this before TOOL-86 fixes the public surface. It doesn't depend on TOOL-87.

## Flow

1. `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain` sets the [ExplainWorkCardTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTask.kt) `cardId` property through `@Option`. [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) no longer wires `providers.gradleProperty("card")`.
2. The task's lookup, report, and failure handling are unchanged. When no ID is given, the failure message names `--card=TOOL-65`. `-Pcard=TOOL-65` now has no effect, so the same failure comes up.

## Constraints and acceptance evidence

- [ExplainWorkCardFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardFunctionalTest.kt) passes the shared `ExplainWorkCardTestSpec` with `--card`. The report must stay identical to the core and CLI output.
- [WorkCardsPluginFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) checks these with `--card`:
  - The missing-ID failure names `--card`.
  - `-Pcard` alone gives that same failure.
  - A second `--configuration-cache` run reuses the cache entry.
  - With `java` applied, only `:explainWorkCard` runs.
  - `help --task explainWorkCard` lists `--card`.
- Dogfood: on this repository, `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain` prints the same report as `-Pcard=TOOL-65` did before the change.
- The task description, the missing-ID message, the [plugin README](../../tools/work-cards-plugin/README.md), and the work card lookup line in [AGENTS.md](../../AGENTS.md) all name `--card`. A search outside `agents.d/work_completed/` finds no `-Pcard`.

## Plan

1. Switch the task to `--card`, update the functional tests, the guidance, and the README in one commit, and run the dogfood comparison.
