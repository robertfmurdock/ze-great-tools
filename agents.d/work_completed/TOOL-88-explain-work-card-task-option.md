# TOOL-88 — Take the explained card as a task option

**Work card protocol: 4**

## Goal

Make `explainWorkCard` take its card ID as a task option, `./gradlew explainWorkCard --card=TOOL-65`, instead of the `-Pcard` project property. This follows the [Gradle playbook](../context/GRADLE_PLAYBOOK.md) rule that per-run task arguments are `@Option` task options. The option belongs to this one task, `help --task explainWorkCard` documents it, and it uses the same flag spelling as the status option from [TOOL-87](../work_completed/TOOL-87-list-work-cards.md).

Remove `-Pcard` without a deprecation period. The plugin hasn't been published ([TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md)), so its only callers are this repository's guidance and tests, and they change in the same commit. Keeping both would leave a setting that no caller uses. Leave archived cards that mention `-Pcard` as they are, since they're snapshots. Land this before TOOL-86 fixes the public surface. It doesn't depend on TOOL-87.

## Flow and component map

1. A caller runs `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain`. [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers the task and supplies the workspace and configured card directories.
2. [ExplainWorkCardTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTask.kt) exposes `cardId` as the `--card` option, uses it with the configured layout, and prints the shared report. Missing input names `--card=TOOL-65`; a project property does not provide the task option.
3. The plugin README and root [AGENTS.md](../../AGENTS.md) show the supported command. Functional TestKit coverage exercises the same task boundary.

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

## Outcome and test walkthrough

Delivered: `explainWorkCard` accepts `--card`; the task description, missing-ID message, README, and agent guidance use that spelling. `-Pcard` is no longer wired.

- A Gradle caller's lookup and report are exercised by [ExplainWorkCardFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardFunctionalTest.kt), which implements the shared [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) through `--card`. The spec checks complete reports and malformed, missing, ambiguous, archived, and configured-layout cases.
- [WorkCardsPluginFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) verifies missing input help text, that `-Pcard` alone still fails, configuration-cache reuse, a task graph containing only `:explainWorkCard`, and `help --task explainWorkCard` documenting `--card`.
- `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain` printed the archived TOOL-65 report. `./gradlew :tools-tests:work-cards-plugin-test:functionalTest -q --console=plain` and `./gradlew check -q --console=plain` passed. `git diff --check` passed.

## Execution Log

- Switched the TestKit adapter to `--card` first; all eight shared scenarios failed against the old task interface, confirming the new option was unsupported.
- Added the task-scoped `@Option`, removed project-property wiring, updated guidance, and added the negative legacy-property and task-help checks. The functional suite then passed.
- Testmints review confirmed the dedicated scenarios arrange a fresh fixture, call the Gradle task in exercise, and assert observable output or task behavior. The repository-wide check and dogfood run passed.
