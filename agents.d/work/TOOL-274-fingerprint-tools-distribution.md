# TOOL-274 — Reuse Fingerprint delivery from an immutable Tools release

**Work card protocol: 7**

## Goal

Let a release operator use Fingerprint to stage and retry signed Tools publications from a published GitHub release, preserving the quota pause and independent channel history. Follow-up from [TOOL-272](../work_completed/TOOL-272-plugin-release-orchestration.md). Preserve existing selective delivery through [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

Start with a tagged version and [Tools distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt). Verify the signed recovery archive, origin and per-item history. Reuse [Fingerprint recovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveAttempt.kt) where it can consume that evidence without re-signing or tagging. Keep npm and Dashboard independent.

## Constraints and acceptance evidence

Rehearse locally with a selected and a retained version, including a deferred origin. Verify exact signatures and destination reads, ambiguous Central state, Portal rejection after Central success, and recovery in a clean checkout. No duplicate upload, premature success, live writes, or changes to pause policy. Retain old release readers.

## Plan

1. Map the published archive and statuses to the evidence needed by Fingerprint. Distinguish trusted previous release files from an unpublished protected attempt. Identify which registry operations can share an implementation.
2. Adopt supported staging and retry paths with local service tests, then remove the displaced release logic and update operator guidance.

## Execution log

- 2026-12-22 — Fingerprint's protected workflow records delivery before GitHub promotion. Tools publishes GitHub first and uses its archive to catch up deferred deliveries. Simply replacing the root task would put registry writes on the wrong side of the publication gate.
