# TOOL-148 — Rehearse a selective Maven release locally

**Work card protocol: 6**

## Goal

Let a maintainer verify that a proposed release produces consistent metadata and works for real consumers before changing any remote publication tasks.

## Flow

1. Give the [Tools build](../../tools/build.gradle.kts) a [publication plan](../work_completed/TOOL-144-preview-selective-publication.md) and an isolated file repository containing release A. Apply its assigned versions before project evaluation. Reject an incomplete or inconsistent assignment instead of filling gaps with the new version.
2. Generate POMs, Gradle module metadata, marker dependencies and [Tools BOM](../../tools/tools-bom/build.gradle.kts) constraints. Validate internal references against planned additions and retained coordinates. Stage only the planned additions for B locally.
3. An independent consumer imports the indicated BOM, omits covered dependency versions and applies plugins at their listed versions. Check the resolved graph and behavior.

## Constraints and acceptance evidence

- Reproduce [TOOL-138](../work_completed/TOOL-138-selective-release-consumers.md) without hand-selecting tasks. A Work Cards core change reaches a plugin user despite an identical implementation JAR. Resolve advanced and retained BOM constraints together. Exercise JVM and JS variants, POM-only and Gradle metadata resolution without composite substitution or cached project artifacts.
- Compare staged coordinates and bytes with the plan. Reject metadata naming a skipped version. Withhold a required artifact to show the consumer check detects it.
- Keep the default release graph unchanged. Use the same version assignment and metadata validation for [deployment](TOOL-145-selective-maven-release.md). No remote writes or independent selection rules.

## Plan

1. Start with a fixed A/B plan from the consumer trial and exercise the local Gradle path. Once the preview emits the plan, repeat with its actual output and verify the full Tools graph.

## Execution log

- 2026-12-19 — TOOL-138 showed that filtering uploads alone left references to nonexistent versions. Keep version assignment, generated metadata and consumer verification together.
