# TOOL-126 — Collect Dashboard test counts under isolation

**Work card protocol: 5**

## Goal

Support Dashboard Test Summary consumers using Gradle Isolated Projects without requiring this repository to enable isolation.

## Flow

1. **Application** — Apply the [plugin](../../tools-plugins/dashboard-test-summary/README.md) at each build root. With isolation enabled, apply the same ID in every subproject. With isolation disabled, the root applies it automatically.
2. **Project counts** — [DashboardTestSummaryPlugin](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) registers the local collector for enabled XML producers and explicit reports. Each project exposes its output as a verification variant.
3. **Build summary** — The root resolves child variants by project path and merges them with its own output provider. [WriteDashboardTestSummary](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt) combines local counts with the configured included builds and writes test-summary.json.

## Constraints and acceptance evidence

Reproduce with `DashboardTestSummaryTest.counts a shared included build once and reuses configuration cache` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Outcome

Gradle 9.9.4 consumers can opt into isolation. Repository defaults and explicit included-build wiring are unchanged.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. DashboardTestSummaryPlugin.kt:28 reads child extensions from the root.
- 2026-12-18 — Reproduced the violation. Gradle rejected GradleLifecycle.beforeProject after settings evaluation, so the project plugin cannot use that hook to configure isolated children. Omitting the ID from the isolated Java child failed variant resolution for :sub. Documented explicit application under isolation.
- 2026-12-18 — Whole-change Gradle and Kotlin review removed cross-project task lookups and passed the root output provider directly. Testmints review added a fresh summary snapshot and a check that the reused graph actually writes the summary.

## Test walkthrough

[DashboardTestSummaryTest](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt) exercises the plugin by ID through TestKit.

1. **Application** — `counts a shared included build once and reuses configuration cache` uses root-only application. Its `under isolation` counterpart applies the ID in the child too. Previously the fixture only exercised ordinary configuration, so illegal access went undetected.
2. **Project counts** — In an isolated included build, `ignores stale XML when a test task disables XML reporting` leaves one root case. `a failing included test contributes its XML while the build fails` checks the failed child task and one failed case. `a producer crash leaves no summary from an earlier attempt` checks the crash and removal of the old summary.
3. **Build summary** — Both composite cases require strict cache storage and reuse, successful summary execution on reuse, and exact totals on both runs. Four passing cases and one shared skip establish that the shared build contributes once.
