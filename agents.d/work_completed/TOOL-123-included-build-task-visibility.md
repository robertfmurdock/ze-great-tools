# TOOL-123 — Show running tasks from included builds in the Gradle check

**Work card protocol: 5**

## Goal

Let someone watching a long composite build see which included task is running while the finished count holds steady. Keep the [existing setup](../../tools/github-checks-plugin/README.md) with one root plugin application and one GitHub check per invocation.

## Flow

1. A contributor runs `./gradlew check` with reporting enabled. The root build schedules work in an included build. The [plugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) follows task dependencies from the root graph to each reachable build graph once.
2. When the included build starts processing a task, the existing predicate passes its build-qualified path to [Activity](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt). The next periodic **Running now** snapshot shows the path and elapsed time if the task is still active.
3. The matching completion removes only that task and records its outcome once. The same check finishes with the Gradle result.

## Constraints and acceptance evidence

- Use supported Gradle APIs. Preserve task actions, outcomes, parallelism, configuration cache reuse and advisory reporting. Never infer active work from scheduled tasks or a quiet interval.
- Extend [ChecksTest.parallelCompositeShowsOnlyTasksStillRunning](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) or add a focused TestKit scenario. Overlap root `:work` and included `:other:work`. Compare captured updates with independently observed task lifetimes. Show both paths together, then just the survivor and the finished task's outcome, then no active tasks at completion. Verify one check per invocation on a fresh graph and cache reuse.
- Run the plugin tests and `./gradlew check -q --console=plain`. The local HTTP fixture proves what the plugin sends. [TOOL-118](../work_completed/TOOL-118-dogfood-gradle-github-checks.md) already covers GitHub accepting updates.

## Outcome

One root application shows active tasks in dependency-connected builds. A build selected solely by a command-line path without a connecting task dependency remains completion-only.

## Execution log

- [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) documented that Gradle 9.9.4 exposes completion events to the plugin. The main build uses a late task predicate for starts. The external Tooling API launcher has different capabilities.
- 2026-12-18 — During [TOOL-118 verification](https://github.com/robertfmurdock/ze-great-tools/runs/155253909109), snapshots at 299 and 340 seconds both showed 1,106 finished tasks and no active path. The check eventually succeeded with 1,133 tasks. Those snapshots establish the visibility gap but cannot identify what occupied that interval.
- 2026-12-18 — A disposable Gradle 9.9.4 composite showed that root `allTasks` omitted `:other:work` while `getDependencies(allWork)` exposed it. Both predicates and completions reached the same service on cache store and reuse. The HTTP regression initially showed only `:work` during independently timed overlap. It passed after graph traversal and path qualification.

## Closeout review

1. **Root plugin** — [GitHubChecksPlugin.observeBuilds](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) visits each dependency's owning graph once, including dependencies of tasks without actions. [ChecksTest.includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) runs a root aggregate twice, requires cache reuse and checks one POST with its own PATCH route per invocation.
2. **Processing** — `observeProcessing` captures the build path and local task path during configuration. Only the predicate signals the shared service. The test compares both HTTP receipt times with action timestamps and checks the exact active paths at each update.
3. **Completion** — Unchanged [Activity.record](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt) removes the matching path. The second update retains only `:work` and reports the included outcome. The final update shows three finishes including the aggregate, no running tasks and success. The local fixture does not contact GitHub.
4. **Review** — Testmints, Gradle and whole-diff review found no further changes needed. Independent compatibility review (about 30 seconds, token count unavailable) confirmed the documented disconnected-build limit without changing the patch.
5. **Validation** — Plugin and repository checks passed, including Markdown links. IDEA reported thread pool exhaustion and did not return README formatting or grammar results. Reviewed the guide manually.
