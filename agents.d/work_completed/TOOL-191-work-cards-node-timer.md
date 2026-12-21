# TOOL-191 — Explain the Work Cards Node skill failure in CI

**Work card protocol: 7**

## Goal

Determine whether the failed recent-work walkthrough reflects inconsistent CLI results, startup and Git cost, or a test deadline. Give RoB evidence for the appropriate scope of the timeout while preserving the packaged workflow.

Add a repeatable diagnosis to the [Work Cards dogfooding log](../work-cards-dogfooding.md) for maintainers investigating the next failed walkthrough.

## Flow

To assess the Node timeout, compare the failed job's evidence with the same packaged walkthrough at both deadlines. The [Node task](../../command-line-tools/work-cards-cli/build.gradle.kts) installs the tarball and passes its launcher to [WorkCardsSkillCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsSkillCliTest.kt). The [diagnosis](../work-cards-dogfooding.md#diagnosing-a-node-skill-walkthrough-failure) maps the runner, phases and failure signatures to the evidence available for the next incident.

## Outcome

A correct walkthrough can exceed two seconds under contention. The original exception remains unavailable, so the matching timer frame supports a timeout without proving it. RoB retains the choice of timeout scope. No test, packaging or build changes.

## Test walkthrough

[RecentWorkSkillTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) covers the sequence in `exportedExamplesTraceLatestArchiveEntryToActiveWorkInBothDirections`. Two snapshots make ART-6 the latest move. The exported examples select it, check both link directions, verify active ART-4 and ART-8 content and report unknown dates after truncation. Comparing stdout also checks the full ordering beyond the first ID. A substituted incoming path failed the exact list assertion at ten seconds.

## Execution log

2026-12-21 — [Build 50742360621](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50742360621) at f5df225f reported one failure in 161 tests, exportedExamplesTraceLatestArchiveEntryToActiveWorkInBothDirections at node:internal/timers:574. [The suite](../../command-line-tools/work-cards-cli/build.gradle.kts) gained a 10-second timeout in 08b2cb03. Existing local XML records 0.736 seconds. Neither observation explains the CI failure.

2026-12-21 — At b6769c59 the seven reports matched across 182 runs. Only the 20-copy stress batches exceeded two seconds. All 40 old-deadline failures reproduced the timer frame after cleanup, and all 40 ten-second controls passed. The [log](../work-cards-dogfooding.md#diagnosing-a-node-skill-walkthrough-failure) records the missing CI evidence, measurements and reproduction steps. Whole-change and Testmints review checked the packaged path, assertion sensitivity and timing source. The discrepancy between XML and Mocha led to using runner durations throughout the comparison.
