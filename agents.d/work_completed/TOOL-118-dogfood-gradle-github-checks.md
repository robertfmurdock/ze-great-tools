# TOOL-118 — Dogfood Gradle GitHub Checks in the Build workflow

**Work card protocol: 5**

## Goal

Let contributors follow this repository's Gradle verification on the commit's Checks page and see how it finished. Use the plugin from the checkout so changes get exercised before [public release](../work/TOOL-102-publish-gradle-github-checks-plugin.md).

## Flow

1. A branch push or manual dispatch starts the [Build job](../../.github/workflows/main.yml).
2. The job has `checks: write` and passes `GRADLE_CHECKS_TOKEN` from `github.token` only to the existing `./gradlew check dashboardTestSummary` step. Actions supplies the repository and SHA defaults.
3. The [root build](../../build.gradle.kts) applies `com.zegreatrob.tools.github-checks` once from the [included tools build](../../settings.gradle.kts). The [plugin](../../tools/github-checks-plugin/README.md) opens one **Gradle** check and updates that same run with progress and the verification result.

## Constraints and acceptance evidence

- Preserve existing job permissions, verification arguments, dashboard output and release behavior. Reporting remains advisory. Other Gradle steps and local builds without the dedicated token stay silent.
- Run `./gradlew check -q --console=plain` without the token to verify local plugin resolution and normal verification. Included builds contribute completed tasks only, so their active tasks need not appear.
- A contributor with Actions and Checks access should inspect one trusted Build run and record the workflow and check links. Confirm one new **Gradle** check for that invocation on the triggering SHA, progress during a long run and a conclusion matching the Gradle step. A green job alone cannot establish that GitHub accepted the updates.

## Outcome

One Gradle check tracked verification through 1,133 finished tasks. It concluded successfully at 15:51:40 UTC, matching [Build step 12](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50328985009/job/155251343841#step:12:1) at 15:51:41 UTC. This verifies the Gradle invocation independently of subsequent release steps.

## Execution log

- [TOOL-101](TOOL-101-gradle-github-checks-plugin.md) established GitHub reporting. The repository already includes the plugin source in its composite build, so this integration can proceed independently of publication.
- Applied the checkout plugin at the root and scoped its opt-in variable to verification. The job's existing tokens and release steps remain unchanged.
- 2026-12-18 — The [main push](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50328985009) at `b6816315a60cb0f435aac92a2494f87074a182d6` had no Gradle check during fingerprinting. Verification began at 15:43:22 UTC. The [Gradle check](https://github.com/robertfmurdock/ze-great-tools/runs/155253909109) opened at 15:43:33. The Checks API showed 309 tasks finished at 10 seconds and 701 at 72 seconds on that same in-progress check. GitHub replaces the summary on each update.

## Closeout review

- **Build job → root build → plugin.** The diff from before `4d861e3c` adds the job permission, the step variable and one root plugin declaration. The Gradle review found no duplicate application or changes to verification arguments, dashboard collection or release wiring. [GitHubChecksPlugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) connects task events and the build result to a shared service. [ChecksClient](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt) requires the dedicated token and defaults to the Actions repository and SHA. [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) retains the created ID for progress and completion.
- **Verification.** The live run exercises the job permission and step scope. The root check passed locally without the token. Testmints review of [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) confirmed that `eachInvocationOwnsItsCheckEvenOnCacheReuse` checks distinct creation IDs, matching update routes and the target SHA. `parallelCompositeShowsOnlyTasksStillRunning` checks completed included work alongside active root-build tasks. `rateLimitStopsRequestsAndWarnsWithoutLeakingCredentials` verifies that a 429 stops reporting while the build succeeds. These fixture tests cover paths the successful API calls cannot exercise.
