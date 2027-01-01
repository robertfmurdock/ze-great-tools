# TOOL-335 — Verify Portal recovery requires a pushed tag

**Work card protocol: 8**

## Goal

Give release owners a working recovery command after Central is interrupted with Portal enabled. Prevent publication under a local-only tag.

## Flow

Follow the printed command after restoring the attempt in a clean clone. The same command must succeed once the missing tag is pushed.

## Constraints and acceptance evidence

Keep one protected processor advance from CompositeRecoveryTest. Set `portal.reject = false` from the start and lose the second Central start reply with Portal configured. Require advice naming `resumeSelectivePortal` and no proof. In a fresh clone run `restoreSelectiveAttempt` successfully. Keep the local candidate tag, delete only the remote ref and run the advised task. Require `Missing remote tag` naming the candidate, unchanged registry writes and no proof. Push that same tag back and repeat the task with no other changes. Require `delivery.tsv` covering the candidate's Central and Portal advances without repeating completed uploads. This positive control rules out a broken restore. The cheaper selected Action test uses `capturePortalRelease` with a file baseline and no protected storage. It skips [the resume decision](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) entirely. Keep its Portal rejection and retry assertions there.

## Outcome and component map

[RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) now verifies the advised Portal resume after a lost Central reply. [CompositeRelease](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRelease.kt) shares the signed producer, protected store, local origin and registries with the optional path. The ordinary test loads only Fingerprint.

### Test walkthrough

The first group succeeds and the second start loses its reply. Require resumeSelectivePortal advice and no proof. A fresh clone restores the attempt. Deleting only the remote tag must prevent proof and leave all registry writes unchanged. Bypassing the remote check made this call succeed unexpectedly. Restoring the same tag must finish both groups, publish and activate Action once, and produce matching Central and Portal rows without duplicate transfers. The cheaper Action refusal test has no protected storage and cannot detect a broken resume flag. It still owns rejection and clearance.

**Independent review** — The coordinator reviewed the fault and passing diff. A fresh reviewer checked the combined fixtures and assertions. The reviewer suggested checking both Central signature reads before Portal submission. Added and verified that observation. See [timings and gaps](TOOL-288-release-rehearsal-retrospective.md#feedback-time).

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
