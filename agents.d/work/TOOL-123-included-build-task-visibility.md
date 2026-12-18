# TOOL-123 — Show running tasks from included builds in the Gradle check

**Work card protocol: 5**

## Goal

Let someone watching a long composite build see which included task is running while the finished count holds steady. Keep the [existing setup](../../tools/github-checks-plugin/README.md) with one root plugin application and one GitHub check per invocation.

## Flow

1. A contributor runs `./gradlew check` with reporting enabled. The root build schedules work in an included build. Today the [plugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) sees that work only when it finishes.
2. When the included build starts processing a task, pass its build-qualified path to [Activity](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt). The next periodic **Running now** snapshot shows the path and elapsed time if the task is still active.
3. The matching completion removes only that task and records its outcome once. The same check finishes with the Gradle result.

## Constraints and acceptance evidence

- Use supported Gradle APIs. Preserve task actions, outcomes, parallelism, configuration cache reuse and advisory reporting. Never infer active work from scheduled tasks or a quiet interval.
- Extend [ChecksTest.parallelCompositeShowsOnlyTasksStillRunning](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) or add a focused TestKit scenario. Overlap root `:work` and included `:other:work`. Compare captured updates with independently observed task lifetimes. Show both paths together, then just the survivor and the finished task's outcome, then no active tasks at completion. Verify one check per invocation on a fresh graph and cache reuse.
- Run the plugin tests and `./gradlew check -q --console=plain`. The local HTTP fixture proves what the plugin sends. [TOOL-118](../work_completed/TOOL-118-dogfood-gradle-github-checks.md) already covers GitHub accepting updates.

## Plan

1. Establish whether the root plugin can observe included task processing and correlate starts with completion paths on the supported Gradle version. Use a minimal composite fixture to check cache reuse. If this requires a different installation model or launcher, document the evidence and tradeoffs for a maintainer decision before changing the consumer contract.
2. Once feasible, deliver the observation path, composite regression coverage and updated consumer guide together.

## Execution log

- [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) documented that Gradle 9.9.4 exposes completion events to the plugin. The main build uses a late task predicate for starts. The external Tooling API launcher has different capabilities.
- 2026-12-18 — During [TOOL-118 verification](https://github.com/robertfmurdock/ze-great-tools/runs/155253909109), snapshots at 299 and 340 seconds both showed 1,106 finished tasks and no active path. The check eventually succeeded with 1,133 tasks. Those snapshots establish the visibility gap but cannot identify what occupied that interval.
