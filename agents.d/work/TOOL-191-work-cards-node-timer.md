# TOOL-191 — Explain the Work Cards Node skill failure in CI

**Work card protocol: 7**

## Goal

Determine whether the failed recent-work walkthrough reflects inconsistent CLI results, startup and Git cost, or a test deadline. Give RoB evidence for the appropriate scope of the timeout while preserving the packaged workflow.

Add a repeatable diagnosis to the [Work Cards dogfooding log](../work-cards-dogfooding.md) for maintainers investigating the next failed walkthrough.

## Flow

[RecentWorkSkillTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) creates two Git snapshots, exports the skill and runs six examples through the adapter. It follows the latest archived ID to both active cards and finally verifies unknown dates with shallow history.

## Constraints and acceptance evidence

Compare repeated focused runs with the packaged Node launcher under light and representative concurrent load. Capture setup, each invocation, outputs, cleanup and total duration. Compare the prior effective deadline with 10 seconds. Check whether any run returns different IDs, dates or links. A passing retry alone cannot isolate the cause. Preserve a failure for incorrect traversal.

## Plan

1. Recover the fullest available failure detail and establish the previous Mocha deadline.
2. Measure the phases and report which explanations the evidence supports, including limits if the failure cannot be reproduced.
3. Check that another maintainer can use the log to reproduce the workload, compare deadlines and distinguish a wrong traversal from an interrupted run. Identify what evidence would resolve any remaining uncertainty.

## Execution log

2026-12-21 — [Build 50742360621](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50742360621) at f5df225f reported one failure in 161 tests, exportedExamplesTraceLatestArchiveEntryToActiveWorkInBothDirections at node:internal/timers:574. [The suite](../../command-line-tools/work-cards-cli/build.gradle.kts) gained a 10-second timeout in 08b2cb03. Existing local XML records 0.736 seconds. Neither observation explains the CI failure.
