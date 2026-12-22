# TOOL-233 — Make the standard Maven inventory the Fingerprint aggregate convention

**Work card protocol: 7**

## Goal

Proposed for [January 2027](TOOL-156-january-major-removals.md), pending RoB’s approval. Let Gradle publishers detect selected POM changes with no aggregate wiring. Preserve explicit production-only and custom choices. [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md) measured existing behavior and simulated the convention.

## Flow

1. On the current major retain production-only omission. Exercise the [upgrade examples](../selective-publication-ideas.md#january-maven-default) with the standard provider and with the convention cleared.
2. At the approved major boundary have [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) supply the standard manifest as a lazy aggregate convention before caller configuration. Keep explicit overrides. Comparison follows that input, audit inspects the intended publish graph independently, and candidate generation repeats the selection at the calculated version.

## Constraints and acceptance evidence

- Record actual current-major distributions and minimum verified versions in TOOL-156. Verify both examples before and after upgrade on supported Gradle versions. Compare omitted, explicit, custom and cleared inputs on a major candidate. Defer the switch if unapproved or migration fails.
- At fixed plugin and project versions, require parity with explicit Maven including empty inventories and included-only publication. Clearing the convention must match production-only and avoid inventory work. Verify selected POM sensitivity, intentional exclusions, enabled omissions caught independently, missing producer failure and separate production and publication projects. Preserve custom provider dependencies and labels.
- Check ordinary lifecycle graphs and larger producer costs. In a disposable [Tools](../../build.gradle.kts) consumer check assemble dry run and saveCandidateFingerprints for default and nativeCli selections. Keep all three production builds and only tools Maven evidence. Verify staged TSV identity.
- Rehearse real version changes separately. Document how to withhold the snapshot override until a trusted compatible baseline exists. Record candidate evidence and the approved disposition in TOOL-156. No API removal assumed.

## Plan

1. Confirm direction with RoB and verify shipped current-major examples. Coordinate examples with [TOOL-231](TOOL-231-fingerprint-composite-guide.md).
2. If approved for the major, deliver convention, regression coverage and upgrade guidance together. Verify the candidate before release.

## Execution log

- 2026-12-21 — Proposed from disposable builds. No implementation or default change authorized by the investigation.
