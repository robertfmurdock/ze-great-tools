# TOOL-125 — Preserve GitHub Checks task visibility under isolation

**Work card protocol: 8**

## Goal

Deliver a GitHub Checks plugin that lets Gradle Isolated Projects consumers see live root and included-build tasks in one check. Keep isolation optional in this repository.

## Flow

The consumer applies the plugin once at the root. During `allWork`, one check shows overlapping `:work` and `:other:work`, then only the survivor, then matching completions and success. When included work runs before any root task starts, the check must show it while it is running.

## Constraints and acceptance evidence

Reproduce with `ChecksTest.includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify both overlap and included work before root execution in both modes, with strict isolation and no reported violations in the opt-in run.

## Defect escape

[TOOL-123](../work_completed/TOOL-123-included-build-task-visibility.md) exercised configuration caching without isolation. Run the same overlap test with strict isolation in the consumer to catch foreign access as well as missing starts.

## Plan

1. Blocked on a supported way for a single root application to observe included task starts under strict isolation. [TOOL-128](../work_completed/TOOL-128-investigate-explicit-github-checks-instrumentation.md) showed why overlap alone is insufficient. When a candidate becomes available, exercise included-only work that spans a reporting interval and finishes before root task execution. Require a live update while that work runs, followed by its completion in the same check.
2. Deliver the start observation through the plugin and verify the overlap sequence, included-only case and diagnostic traversal. If a solution requires launcher cooperation or weaker live coverage, bring that contract change to RoB with the failing sequence.
3. Record who reviewed the included-only sequence and what evidence rules out a completion-only update.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. GitHubChecksPlugin.kt:47–60 reads other projects’ graph tasks and mutates predicates. Diagnostic repository check also overflows at line 50.
- 2026-12-18 — Reproduced with `--isolated-projects` on the inner TestKit runner. Strict configuration discarded the entry with one problem, foreign tasks in the graph. Inspected the wrapper's generated Gradle API jar. BuildEventsListenerRegistry exposes only onTaskCompletion. IncludedBuild.task returns a TaskReference with no configuration hook. GradleLifecycle callbacks are build-local. Tooling API TaskStartEvent requires an external launcher, as [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) found. A root-local predicate cannot show the included task during overlap.
- 2026-12-18 — A disposable `help --isolated-projects --configuration-cache` build registering `gradle.taskGraph.beforeTask` discarded its entry because Gradle rejects that listener. Repository `check --dry-run --isolated-projects -Dorg.gradle.isolated-projects.diagnostics=true --stacktrace` reproduced the overflow in observeBuilds at line 50. Changing recursion alone would retain the forbidden access.
- 2026-12-18 — With the temporary isolation flag removed, the unchanged overlap test passed. Fresh and reused runs each sent one POST and three PATCHes with both paths, then only :work and the included completion, then no active paths, three finishes and success.
