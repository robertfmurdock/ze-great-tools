# TOOL-283 — Keep release rehearsal selection out of Dashboard reporting

**Work card protocol: 7**

## Goal

Maintainers can request release test totals without implicitly running the signed composite recovery rehearsal. Keep the rehearsal directly callable and preserve deliberate release gates. Limit the change to Tools unless a supported Dashboard API change is separately agreed.

## Flow and component map

[checkRelease](../../build.gradle.kts) requests check and dashboardTestSummary. The [Dashboard collector](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) schedules enabled XML producers and passes their directories to [CollectJUnitCounts](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt). [Fingerprint](../../tools/fingerprint-plugin/build.gradle.kts) keeps XML for test and functionalTest. Only rehearseSelectiveRelease disables XML, so neither the task nor its directory participates. The [explicit recovery command](../../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries) still selects the tagged tests with HTML reporting.

## Outcome

Restored the [TOOL-268 opt-in contract](../failure-log.md#tool-268). Excluding the tag from functionalTest alone missed the independent reporting path. No release gate requires recovery. Dashboard's API and release wiring are unchanged.

## Execution log

- 2026-12-23 — A dry run of `:tools:fingerprint-plugin:collectDashboardProjectTestCounts` selected the rehearsal. Ordinary check omitted it. Four of five sampled main builds ran it. In [run 51250002872](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872) checkRelease finished 64 seconds after check. That interval includes reporting. The local release dry run rejected a mismatched preview plan.
- 2026-12-23 — Reproduced selection through checkRelease using the existing 9.9.8 plan. Disabling rehearsal XML at registration removes the producer and stale input together. An execution-only skip would still expose the directory.
- The four earlier main jobs with rehearsal execution logged 27.69, 0.14, 56.31 and 63.78 seconds from check to checkRelease (jobs 158189884901, [run 51222852692](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51222852692), 158288205727 and 158306799584 respectively). Job 158092671272 without rehearsal logged 0.10 seconds with cached Fingerprint results. Parallel work and cache hits prevent attributing a saving. No post-change hosted timing was available.

## Test walkthrough

- Dry runs of check and checkRelease (`-PnativeCli=linuxX64 -Pversion=9.9.8 --no-configuration-cache` for release) selected test and functionalTest without rehearsal. Release retained verifyPublicationPreview and dashboardTestSummary.
- The standalone Fingerprint collector dry run selected both ordinary suites without rehearsal. Actual collection counted 181 passes across 30 reports, matching 72 unit and 109 functional cases with one old recovery case still on disk.
- [DashboardTestSummaryTest](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt) extends the existing TestKit build in `runs the XML producer but skips the rehearsal and its stale XML`. With XML enabled the rehearsal appeared as SUCCESS and failed the absence assertion. With XML disabled the ordinary test succeeds, rehearsal is absent and only the root and ordinary case count. The same suite's `a failing included test contributes its XML while the build fails` verifies the failed task and one failure in two cases. Review retained one mixed project to expose accidental exclusion of both tasks. It took 3.21 s initially and 0.41 s warm, with no added build invocation.
- The direct rehearsal dry run selected rehearseSelectiveRelease. Recovery itself was not executed. Gradle and test review found no new task dependency or production API needed.
