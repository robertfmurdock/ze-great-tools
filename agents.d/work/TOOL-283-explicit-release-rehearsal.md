# TOOL-283 — Keep release rehearsal selection out of Dashboard reporting

**Work card protocol: 7**

## Goal

Maintainers can request release test totals without implicitly running the signed composite recovery rehearsal. Keep the rehearsal directly callable and preserve deliberate release gates. Limit the change to Tools unless a supported Dashboard API change is separately agreed.

## Flow

The [root checkRelease](../../build.gradle.kts) requests check and dashboardTestSummary. The [Dashboard collector](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) schedules enabled test tasks producing XML. That includes [rehearseSelectiveRelease](../../tools/fingerprint-plugin/build.gradle.kts), even though functionalTest excludes its tag. Make the release entry point own any required rehearsal. Report fresh results for the intended suites.

## Constraints and acceptance evidence

- Compare the task graphs for check, checkRelease with a matching plan, the Fingerprint collector alone and the explicit rehearsal. The collector alone must omit the rehearsal. Retain ordinary functional tests, failure propagation and accurate totals even with old rehearsal XML on disk.
- A dry run proves selection only. Use existing Dashboard tests for counts. Follow [rehearsal guidance](../context/TESTING.md#tests-and-temporary-experiments) for execution. If release policy requires the rehearsal, retain an explicit dependency and report its cost separately.

## Plan

1. Restore the [TOOL-268 opt-in contract](../failure-log.md#tool-268). The tag exclusion covered functionalTest but missed Dashboard's independent dependency. Extend the collector selection check to catch this path while retaining ordinary XML producers.
2. Separate scheduling from counting at the narrowest supported boundary. Verify the graphs and totals together and compare the interval between check and checkRelease on comparable builds.

## Execution log

- 2026-12-23 — A dry run of `:tools:fingerprint-plugin:collectDashboardProjectTestCounts` selected the rehearsal. Ordinary check omitted it. Four of five sampled main builds ran it. In [run 51250002872](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872) checkRelease finished 64 seconds after check. That interval includes reporting. The local release dry run rejected a mismatched preview plan.
