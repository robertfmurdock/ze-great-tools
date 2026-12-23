# TOOL-274 — Reuse Fingerprint delivery from an immutable Tools release

**Work card protocol: 7**

## Goal

Let a release operator use Fingerprint to stage and retry signed Tools publications from a published GitHub release, preserving the quota pause and independent channel history. Follow-up from [TOOL-272](../work_completed/TOOL-272-plugin-release-orchestration.md). Preserve existing selective delivery through [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

Start with a tagged version and [distributeRelease or catchUpTools](../../build.gradle.kts). Follow [Central and Portal tasks](../../tools/build.gradle.kts) through [Tools distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and [Maven recovery](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenRecovery.kt). Verify the signed recovery archive, origin and per-item history. Reuse [Fingerprint recovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveAttempt.kt) where it can consume that evidence without re-signing or tagging. Keep npm and Dashboard independent.

## Constraints and acceptance evidence

Rehearse locally with a selected and a retained version, including a deferred origin. Verify exact signatures and destination reads, ambiguous Central state, Portal rejection after Central success, and recovery in a clean checkout. No duplicate upload, premature success, live writes, or changes to pause policy. Retain old release readers.

**Customer simplification is required for closeout.** Show at least one complete staging or retry responsibility that Tools can delete because a supported Fingerprint path now owns it. For example, after Central succeeds and Portal rejects a release, identify who decides what to retry and show which writes occur on resume. Sharing a helper while Tools still makes the same decision does not satisfy this requirement.

- Compare the same operator scenarios before and after adoption. Link the removed Tools code, its Fingerprint replacement and the assertions that protect the handoff. Explain which decisions remain in Tools and why.
- Account for the full customer change across workflows, Gradle wiring, adapters and release code. Report production lines added and removed separately from plugin implementation and tests. Compare recurring commands, configuration and manual steps. Include any new evidence translation or duplicate checks in the cost.
- If the new wiring recreates the displaced work or no complete responsibility can move safely, keep the card open. Record the missing capability and the smallest change that would let Tools remove that work.

## Plan

1. Capture the current caller path and name the Tools responsibility and code expected to disappear. Map the published archive and statuses to the evidence needed by Fingerprint. Distinguish trusted previous release files from an unpublished protected attempt.
2. Adopt supported staging and retry paths with local service tests, then remove the displaced release logic and update operator guidance.

## Execution log

- 2026-12-22 — Fingerprint's protected workflow records delivery before GitHub promotion. Tools publishes GitHub first and uses its archive to catch up deferred deliveries. Simply replacing the root task would put registry writes on the wrong side of the publication gate.
- 2026-12-22 — After [TOOL-273](../work_completed/TOOL-273-fingerprint-tools-planning.md) shared the advance calculation but left most planning in Tools, RoB requested explicit evidence that delivery adoption simplifies the caller.
