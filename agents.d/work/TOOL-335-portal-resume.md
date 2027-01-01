# TOOL-335 — Verify Portal recovery requires a pushed tag

**Work card protocol: 8**

## Goal

Give release owners a working recovery command after Central is interrupted with Portal enabled. Prevent publication under a local-only tag.

## Flow

Follow the printed command after restoring the attempt in a clean clone. The same command must succeed once the missing tag is pushed.

## Constraints and acceptance evidence

Keep one protected processor advance from CompositeRecoveryTest. Set `portal.reject = false` from the start and lose the second Central start reply with Portal configured. Require advice naming `resumeSelectivePortal` and no proof. In a fresh clone run `restoreSelectiveAttempt` successfully. Keep the local candidate tag, delete only the remote ref and run the advised task. Require `Missing remote tag` naming the candidate, unchanged registry writes and no proof. Push that same tag back and repeat the task with no other changes. Require `delivery.tsv` covering the candidate's Central and Portal advances without repeating completed uploads. This positive control rules out a broken restore. The cheaper selected Action test uses `capturePortalRelease` with a file baseline and no protected storage. It skips [the resume decision](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) entirely. Keep its Portal rejection and retry assertions there.

## Plan

1. Extend [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt). Show that incorrect advice or bypassing the remote check fails the scenario.
2. Compare matched functional suite and check times before and after the change. Report the added fixture cost and any remaining coverage gap to [TOOL-288](TOOL-288-release-rehearsal-retrospective.md).
3. Record who checked whether the scenario catches the regression and which evidence they used.

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
