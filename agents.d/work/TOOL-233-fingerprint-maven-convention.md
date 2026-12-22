# TOOL-233 — Incubate Maven inclusion in Fingerprint aggregates

**Work card protocol: 7**

## Goal

Let Gradle callers adopt Maven coverage or pin production-only behavior now. Deliver verified migration examples in the [Fingerprint guide](../../tools/fingerprint-plugin/README.md) and regression coverage for both choices. Keep omitted wiring production-only on this major. [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md) found the existing property sufficient.

## Flow

1. In the root build, set the aggregate’s publicationManifest from the standard generator to include Maven. To retain production-only behavior, leave explicit providers out and call publicationManifest.unsetConvention(). Keep custom producers and their dependencies intact.
2. Compare at the previous version, audit the intended publish graph independently and regenerate at the candidate version. Explain when the caller must withhold the snapshot override until a new trusted stable baseline exists.
3. Pass the verified examples and evidence to [TOOL-156](TOOL-156-january-major-removals.md#fingerprint-maven-inclusion). This card closes on current-major delivery.

## Constraints and acceptance evidence

- Start with the [measured examples](../selective-publication-ideas.md#january-maven-default). Verify omitted and cleared inputs yield the same digest and skip Maven producers. Explicit inclusion must detect a selected POM change, including through an included build with no Maven at root. Check empty inventories and missing producer failure.
- Preserve custom provider precedence, dependencies, target labels and independent production and publication selection. Verify intentional exclusions and audit detection of enabled omissions. Reuse existing coverage and add focused tests for gaps.
- Check ordinary lifecycle graphs. In a disposable [Tools](../../build.gradle.kts) consumer check assemble dry run and saveCandidateFingerprints for default and nativeCli selections. Keep all three production builds and only tools Maven evidence. Verify staged TSV identity.
- Record the current-major build tested and any available shipped evidence. Keep examples runnable without a new switch or a major candidate. Coordinate with [TOOL-231](TOOL-231-fingerprint-composite-guide.md) by reusing whichever example lands first.

## Plan

1. Replay the provider and opt-out examples against the current plugin and check existing functional coverage for each observable result.
2. Deliver the migration instructions and missing regression coverage together. Link the results from TOOL-156.

## Execution log

- 2026-12-21 — Proposed from disposable builds. No implementation or default change authorized by the investigation.
- 2026-12-21 — RoB confirmed incubation now. TOOL-156 owns the possible default switch, upgrade verification and cleanup.
