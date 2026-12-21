# TOOL-125 — Preserve GitHub Checks task visibility under isolation

**Work card protocol: 7**

## Goal

Deliver a GitHub Checks plugin that lets Gradle Isolated Projects consumers see live root and included-build tasks in one check. Keep isolation optional in this repository.

## Flow

allWork runs overlapping :work and :other:work. One check must show both, then only the survivor, then matching completions and success.

## Constraints and acceptance evidence

Reproduce with `ChecksTest.includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Defect escape

[TOOL-123](../work_completed/TOOL-123-included-build-task-visibility.md) exercised configuration caching without isolation. Run the same overlap test with strict isolation in the consumer to catch foreign access as well as missing starts.

## Plan

Blocked on how to collect starts under isolation. Keep the single root application and live paths until a supported start source or a revised consumer contract is agreed. Verify the local HTTP sequence and diagnostic check traversal after the change.

[TOOL-128](../work_completed/TOOL-128-investigate-explicit-github-checks-instrumentation.md) confirmed explicit participation during overlap, but the root reporter started after included-only work ended. Wait for a supported start source.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. GitHubChecksPlugin.kt:47–60 reads other projects’ graph tasks and mutates predicates. Diagnostic repository check also overflows at line 50.
- 2026-12-18 — Reproduced with `--isolated-projects` on the inner TestKit runner. Strict configuration discarded the entry with one problem, foreign tasks in the graph. Inspected the wrapper's generated Gradle API jar. BuildEventsListenerRegistry exposes only onTaskCompletion. IncludedBuild.task returns a TaskReference with no configuration hook. GradleLifecycle callbacks are build-local. Tooling API TaskStartEvent requires an external launcher, as [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) found. A root-local predicate cannot show the included task during overlap.
- 2026-12-18 — A disposable `help --isolated-projects --configuration-cache` build registering `gradle.taskGraph.beforeTask` discarded its entry because Gradle rejects that listener. Repository `check --dry-run --isolated-projects -Dorg.gradle.isolated-projects.diagnostics=true --stacktrace` reproduced the overflow in observeBuilds at line 50. Changing recursion alone would retain the forbidden access.
- 2026-12-18 — With the temporary isolation flag removed, the unchanged overlap test passed. Fresh and reused runs each sent one POST and three PATCHes with both paths, then only :work and the included completion, then no active paths, three finishes and success.
