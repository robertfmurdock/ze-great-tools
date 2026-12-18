# TOOL-126 — Collect Dashboard test counts under isolation

**Work card protocol: 5**

## Goal

Support Dashboard Test Summary consumers using Gradle Isolated Projects without requiring this repository to enable isolation.

## Flow

dashboardTestSummary collects project results and merges the shared included build once. Expect five cases, four passed and one skipped.

## Constraints and acceptance evidence

Reproduce with `DashboardTestSummaryTest.counts a shared included build once and reuses configuration cache` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Plan

Move producer configuration to the owning project and consume counts through variants. Preserve root application behavior or surface any required contract decision. Check stale XML and failing producers as well as totals.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. DashboardTestSummaryPlugin.kt:28 reads child extensions from the root.
