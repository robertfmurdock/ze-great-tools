# TOOL-145 — Publish changed Tools modules and retain compatible versions

**Work card protocol: 6**

## Goal

Let a maintainer release changed Tools publications under one Tagger version while reusing unchanged Maven coordinates. Preserve ordinary BOM-based dependency resolution and plugin application. Deliver a reversible stable release path with an isolated rehearsal before adoption.

## Flow

1. Today the [Tools release](../../tools/build.gradle.kts) selects all Maven publish tasks. For an enabled stable release, use the [preview decisions](TOOL-144-preview-selective-publication.md) to assign versions before Gradle generates publication metadata. Validate the decision against the actual inputs before writes.
2. Generate POMs, Gradle module metadata, marker dependencies and [Tools BOM](../../tools/tools-bom/build.gradle.kts) constraints using the selected and retained versions. Check every internal reference against the proposed additions and retained coordinates.
3. Select only required uploads and staging work. Keep Portal publication distinct and prevent marker or implementation references to versions omitted from the plan. Carry the resulting choices into the [release version record](TOOL-143-release-publication-versions.md).
4. A separate consumer imports the indicated BOM without versions on covered dependencies and applies plugins at their listed versions. Verify the delivered behavior and the actual resolved graph.

## Constraints and acceptance evidence

- Rehearse a full A and selective B in isolated local repositories using the real release selection. Reproduce [TOOL-138](../work_completed/TOOL-138-selective-release-consumers.md) without hand-picking tasks. A Work Cards core edit must reach the plugin user even when the plugin JAR is identical. Exercise changed and retained BOM constraints together and verify JVM, JS, POM-only and Gradle metadata resolution without composite substitution.
- Compare uploaded coordinates and bytes with the preview. Withhold a required artifact to prove the consumer check fails. Reject stale plans and unsafe reuse before writes. Demonstrate an explicit full release at a fresh version when comparison is unavailable.
- Verify no Central staging for zero additions and no duplicate uploads of retained versions. Preserve snapshots, aggregate Tagger behavior, GitHub downloads, npm and Dashboard. Check stable and snapshot task graphs. [TOOL-141](TOOL-141-retry-maven-publication.md) handles incident repair.
- Exercise rollback to full publication. Local evidence does not establish live Portal or Central acceptance. Keep activation a maintainer decision. No live upload as a test.

## Plan

1. Rehearse the full path locally using a representative dependency family and a retained publication. Use the preview's version assignments once available. Keep metadata generation and upload selection together.
2. Extend to the enabled Tools graph, verify consumer discovery and document activation and rollback. Integrate with the [root release](../../build.gradle.kts) only when the same plan drives the checked metadata, task selection and release assets.

## Execution log

- 2026-12-19 — The local consumer trial required retained versions before project evaluation. Merely filtering upload tasks left references to nonexistent versions.
