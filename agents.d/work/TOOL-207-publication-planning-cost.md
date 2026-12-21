# TOOL-207 — Measure the cost of preparing stable publication

**Work card protocol: 7**

## Goal

Help release maintainers decide whether any of the four Gradle invocations before monitored verification can be combined safely and whether doing so would save time through verification.

## Flow

After Version, [Build](../../.github/workflows/main.yml) collects [Linux CLI inputs](../../command-line-tools/build.gradle.kts) at the candidate, saves candidate fingerprints without native variants, previews at the comparison version and generates the version record under [planned assignments](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt). [checkRelease](../../build.gradle.kts) consumes that record. Snapshots skip preparation.

## Constraints and acceptance evidence

- Account for startup, configuration, task execution and external reads as far as logs or Gradle profiles allow. Identify which inputs must exist before each configuration and which can flow between tasks in one graph. Include nested builds and costs shifted into checkRelease.
- Compare repeated runs on the same revision, candidate, staged evidence, toolchain and starting cache state. Keep first and warm runs separate. Report ranges and limits. Distinguish local rehearsal from hosted Linux timing.
- For any viable alternative, compare CLI inputs, inventories, selections, retained versions, launcher classpaths and preview validation with the existing path. Stale evidence must still fail. Preserve monitored tests and summary, smoke verification and release-only signing. No live release, registry writes or CI changes.

## Plan

1. Trace the four calls in the [release procedure](../context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication). Profile a selective stable case in a disposable checkout. Use existing hosted timings as context.
2. Rehearse a smaller graph only if its configuration inputs permit it. Document the measured costs, required boundaries and any supported change in the release procedure. Leave adoption to maintainers.

## Execution log

- 2026-12-21 — [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md#hosted-comparison) measured 52s of preparation in #1596 versus 37s in #1594. CLI input collection moved out of Build, so the difference cannot establish added overhead.
