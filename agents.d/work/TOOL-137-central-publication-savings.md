# TOOL-137 — Measure avoidable Maven Central uploads

**Work card protocol: 5**

## Goal

Estimate how much stable Maven Central upload volume comes from repeated payloads. Identify the largest sources of avoidable bytes and any simpler way to reduce them. Leave releases unchanged.

## Flow

1. Start with the [Tools release](../../tools/build.gradle.kts) at a known stable version. Inventory the Sonatype publications selected when publishing is enabled. Separate Maven coordinates and their files from Gradle projects and other registries.
2. Compare two revisions at the same version and publication targets using [Fingerprint](../../tools/fingerprint-plugin/README.md) and the actual Maven outputs. Then generate the next version's metadata to expose changes caused by the version bump itself.
3. Report file sizes and reasons by coordinate. Separate changed binaries, metadata changes, unchanged payloads and unknowns. Show the full upload total and an upper bound on avoidable bytes, grouping files by publication. State the assumptions behind that bound. Consumer compatibility and registry availability are outside this estimate.

## Constraints and acceptance evidence

- Reproduce the [TOOL-135](../work_completed/TOOL-135-project-fingerprint-report.md) Work Cards case or an equivalent local pair. An identical plugin JAR with a changed runtime dependency must appear as a metadata change. Account for sources, documentation, multiplatform variants, Gradle module metadata, the BOM and plugin markers where present. Identify publications absent from Fingerprint.
- Reconcile the inventory with the stable task graph. [TOOL-136](../work_completed/TOOL-136-pause-maven-publishing.md) recorded 50 Sonatype uploads before the pause. Explain differences. Exclude snapshots, Portal uploads and GitHub downloads from the Central estimate.
- Compare a focused edit with a change to a widely used library. Give reproducible revisions or fixture changes, versions, totals and assumptions. Label local bytes as estimates of quota impact. A count of matching artifacts cannot establish savings.
- Use existing Gradle outputs or temporary local Maven repositories. No registry writes or permanent reporting task required for this decision.

## Plan

1. Inventory and size one full stable publication set.
2. Compare the two change patterns and recommend whether to pursue selective publication, reduce specific payloads or keep the current policy. Record the byte breakdown and recommendation here even if no savings are found.

## Execution log

- 2026-12-19 — TOOL-135 found 28 matching artifact hashes out of 39 across 5.10.0 and 5.11.0. The quota concerns bytes and the unit of publication includes more than those artifacts.
