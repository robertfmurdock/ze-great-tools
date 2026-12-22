# TOOL-234 — Preserve included production inputs after early aggregate realization

**Work card protocol: 7**

## Goal

Keep a composite release from silently ignoring production changes when another plugin realizes aggregateFingerprints before the caller selects included builds.

## Flow

Configure the root plugin, realize tasks, then add lib to includedBuilds. Request :aggregateFingerprints. The project report should include lib and its selected api project, and a production edit there should change the digest even with Maven omitted.

## Constraints and acceptance evidence

Keep included producer dependencies, independent Maven selection, isolation and configuration cache reuse. Compare early and ordinary realization. Verify a production-only edit and an excluded project control.

## Defect escape

The early realization test checked only Maven rows. Extend the [composite test](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt) to check production membership after realizing the aggregate.

## Plan

1. Reproduce with tasks.all { } before both selections, then isolate root aggregate realization. Trace [addIncludedBuilds](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) reading the selection during configuration. Preserve lazy selection through dependency resolution.

## Execution log

- 2026-12-21 — [TOOL-233](../work_completed/TOOL-233-fingerprint-maven-convention.md), Gradle 9.9.4. Replacing both early generator lookups with tasks.all { } left only app in production while Maven still included :lib :api alias. Selecting builds before aggregate realization worked.
