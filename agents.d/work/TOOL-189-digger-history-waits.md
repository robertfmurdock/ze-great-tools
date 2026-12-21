# TOOL-189 — Assess fixed waits in Digger history fixtures

**Work card protocol: 7**

## Goal

Which of the 17 waits in the shared contribution scenarios actually establish Git ordering? Give RoB evidence for retaining or replacing them while preserving release boundaries and credit across adapters.

Give fixture authors a worked Git ordering example in the [test review guidance](../context/TESTING.md#test-review) so they can tell when a pause affects the result.

## Flow

[All](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) and [current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) fixtures create commits and tags, pause between operations and run the report. Git orders tags by tagger date with a refname tie-break. Trace each pause to the asserted tag, date, ancestry or credit.

## Constraints and acceptance evidence

Start with willConsiderThePathWithTheMostTagsTheTrunk. Compare tied timestamps and deliberately ordered fixture dates. Distinguish commit and tag clocks. Show the assertion still catches a wrong boundary. Compare fresh targeted CLI and plugin case times, separating test time from build elapsed time. Avoid adding timing assertions.

## Plan

1. Map waits to required ordering and identify cases where tied dates change results.
2. Compare deterministic setup with the current fixtures and report which waits remain justified.
3. Use the example to identify the relevant clock, reproduce the tied and ordered cases and predict which assertion changes. Link actionable follow-up work for any fixture changes that need a separate decision.

## Execution log

2026-12-21 — [TOOL-184](../work_completed/TOOL-184-digger-lightweight-release-boundaries.md) touched both specs. The delays predate this week and total 18.6 seconds per complete pass through both lists. Existing JVM CLI and plugin XML show 2.604 and 3.817 seconds for the example with two 1.1-second delays. As in [TOOL-173](../failure-log.md#tool-173), passing assertions alone cannot justify that cost.
