# TOOL-244 — Retry an interrupted local Maven stage safely

**Work card protocol: 7**

## Goal

Let a release owner rerun the same staging request after interruption without restoring a whole file repository or overwriting an existing release.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Today [staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) refuses any existing candidate directory. Run the same included-build staging task with the original plan after one publication succeeds and another fails.
2. Verify completed additions against the exact staged candidate, preserve retained versions and finish missing work. Isolate partial work so retry can discard only its own incomplete output.
3. Return success only for the complete verified selection. Identify conflicting coordinates and leave foreign files intact.

## Constraints and acceptance evidence

- Interrupt after one addition and during another. Retry to completion, then repeat. Verify the completed artifact stayed untouched, the missing artifact resolves and replay writes no publication again.
- Change a staged JAR without changing its name or size, then separately change the plan or producer input. Reject unsafe reuse. Comparison hashes at a different version cannot establish candidate identity.
- Exercise the existing local helper. No remote overwrite, registry retry policy or new release record is required.

## Plan

1. Replace the blanket existing-directory rejection with verified reuse and conflict reporting for a completed addition.
2. Make interrupted writes recoverable and replace the manual restore instruction in the [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally).

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
