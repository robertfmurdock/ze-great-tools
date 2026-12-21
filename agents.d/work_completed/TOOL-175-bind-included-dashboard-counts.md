# TOOL-175 — Register a dashboard build and its counts together

**Work card protocol: 6**

## Goal

Let a composite owner add a participating build once without accidentally reading yesterday’s counts. [TOOL-162](../work_completed/TOOL-162-assess-dashboard-test-summary.md) reproduced that mistake. RoB decides whether to adopt the example and repository migration.

## Flow

In the [guide](../../tools-plugins/dashboard-test-summary/README.md) and [root build](../../build.gradle.kts), resolve each selected name once with gradle.includedBuild. Supply includedCounts.from with a file collection rooted at that build’s projectDir, pointing to build/dashboard/build-test-counts.json and builtBy its :dashboardTestSummaryCounts task. The summary schedules the producer and reads its file. Keep existing plugin application, explicit files and dependsOn available for custom layouts. No new public API.

## Constraints and acceptance evidence

- Extend the [composite scenarios](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt). Compare split and paired wiring with a renamed build in a nonmatching directory, isolation off/on and fresh/reused configuration cache. Change a producer case between runs. Require current exact v1 totals including a shared build once and the failed assertion despite build failure. A producer crash must leave no summary.
- Compare root task graph and totals over the same inputs before and after. Preserve participating builds. Check both summary and counts entry points, since the file dependency reaches both. No claim of shard completeness.
- No deprecation. Any future replacement must ship alongside the tested original before deprecation and go through [TOOL-156](../work/TOOL-156-january-major-removals.md) for removal.

## Outcome

RoB approved adopting both changes if verified. The guide and root now bind the file and task together. Custom paths and separate dependencies remain supported.

## Execution log

- With split registration, both isolation modes refreshed a renamed build on cache reuse. Removing just its dependency and seeding its previous counts reproduced stale output in both modes. The changed assertion expected three passes and one failure but observed four passes and no failure.
- Repeated the same scenarios with paired registration. Kept the paired fixture in the suite to avoid running both versions on every push. The suite took 8.0 s paired and 10.4 s in the available earlier report, including variable TestKit startup.
- Compared separate root invocations of `:dashboardTestSummary` then `:dashboardTestSummaryCounts` before and after. Both returned 1,824 passes, zero failures and zero skips across 145 reports. Summary task paths were identical. Counts previously read existing files without scheduling any included producers. It now schedules all three and their prerequisites (99 to 467 actionable tasks). Its graph matches summary except for the root output and summary cleanup tasks. These local totals cannot establish shard completeness.

## Closeout review

- **Component map** — The guide and root resolve each Gradle name once. The file collection carries its producer into both consumers of `includedCounts` in [configureBuild and registerSummary](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt). [MergeJUnitCounts and WriteDashboardTestSummary](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt) sum those inputs. Gradle review found no need for plugin changes or a second dependency list.
- **Test walkthrough** — In the linked composite scenarios, `counts shared once and refreshes renamed build counts on cache reuse` and its isolation variant select `renamed` in directory `left`. Fresh and reused v1 summaries each contain one shared skip. Editing the report changes one pass to a failure. TestMints review confirmed the stale-file fault fails that comparison. With the same wiring, `a failing included test contributes its XML while the build fails` checks the failed task and one pass plus one failure. `a producer crash leaves no summary from an earlier attempt` checks the crash and deletion despite old XML. `ignores stale XML when a test task disables XML reporting` leaves only the root pass.
