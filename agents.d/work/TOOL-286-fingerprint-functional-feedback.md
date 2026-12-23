# TOOL-286 — Shorten Fingerprint selective publication functional tests

**Work card protocol: 7**

## Goal

Fingerprint contributors can verify publication selection and recovery decisions faster while retaining end-to-end evidence of Gradle wiring and published artifacts.

## Flow

`:tools:fingerprint-plugin:functionalTest` runs [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt). Trace each scenario from its publication inputs through the consumer build to the observed selection, artifact or rejection. Reduce repeated Gradle work where the same decision is observable directly.

## Constraints and acceptance evidence

- Compare class and suite times with the same warm outputs, filters and concurrency. Count consumer builds avoided and account for every original distinguishing assertion. Separate cold TestKit startup from repeated work.
- Preserve real builds for Gradle task selection, artifact production, signing and cross-invocation handoffs where those interactions determine the result. Keep negative cases capable of catching the original defect. Do not substitute the optional composite rehearsal for routine coverage.

## Plan

1. Start with the [TOOL-280 build counts](../work_completed/TOOL-280-root-selective-publication-tests.md#execution-log) and [TOOL-281 retained interactions](../work_completed/TOOL-281-fingerprint-test-feedback.md#execution-log). Identify a remaining invocation whose removal preserves a named observation. If none qualifies, record why and stop before changing tests.
2. Remove that repeated work and retain a representative integration path. Compare outcomes and timings before extending the change to another group.

## Execution log

- 2026-12-23 — [Planning correction](../failure-log.md#tool-286-and-tool-287). TOOL-280 already removed 30 nested builds. Its 33-case measurements were 40.309 and 33.073 seconds. The concurrent sample below does not establish a regression.

- 2026-12-23 — In the six-suite concurrent rerun, Fingerprint functionalTest took 77.6 seconds. RootSelectivePublicationFunctionalTest accounted for 30.2 seconds across 33 cases. This is separate from Dashboard rehearsal scheduling.
