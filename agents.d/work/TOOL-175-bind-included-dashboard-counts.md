# TOOL-175 — Register a dashboard build and its counts together

**Work card protocol: 6**

## Goal

Let a composite owner add a participating build once without accidentally reading yesterday’s counts. [TOOL-162](../work_completed/TOOL-162-assess-dashboard-test-summary.md) reproduced that mistake. RoB decides whether to adopt the example and repository migration.

## Flow

In the [guide](../../tools-plugins/dashboard-test-summary/README.md) and [root build](../../build.gradle.kts), resolve each selected name once with gradle.includedBuild. Supply includedCounts.from with a file collection rooted at that build’s projectDir, pointing to build/dashboard/build-test-counts.json and builtBy its :dashboardTestSummaryCounts task. The summary schedules the producer and reads its file. Keep existing plugin application, explicit files and dependsOn available for custom layouts. No new public API.

## Constraints and acceptance evidence

- Extend the [composite scenarios](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt). Compare split and paired wiring with a renamed build in a nonmatching directory, isolation off/on and fresh/reused configuration cache. Change a producer case between runs. Require current exact v1 totals including a shared build once and the failed assertion despite build failure. A producer crash must leave no summary.
- Compare root task graph and totals over the same inputs before and after. Preserve participating builds. Check both summary and counts entry points, since the file dependency reaches both. No claim of shard completeness.
- No deprecation. Any future replacement must ship alongside the tested original before deprecation and go through [TOOL-156](TOOL-156-january-major-removals.md) for removal.

## Plan

1. Prove the paired example in TestKit, then switch the guide and root registrations together on the current major. Keep custom output paths explicit.
