# TOOL-334 — Verify draft notes survive an interrupted publication

**Work card protocol: 8**

## Goal

Give Tagger maintainers a routine check that retrying an interrupted draft publishes the agreed release notes exactly once.

## Flow

A fresh Tagger project resumes the saved attempt through `githubReleasePublish`. GitHub accepts the edit but loses the reply. Tagger reads back the published assets and notes.

## Constraints and acceptance evidence

Add a sibling to `conflictingDraftOrIncompletePublicationStopsWithoutWrites` in AdditionalTasksFunctionalTest. Reuse its verified release settings and local GitHub responses. `failedEditConfirmedPublished` exercises the ordinary edit path and skips upload. Interrupt the last of two uploads, then run `githubReleasePublish` in a fresh project with only the saved attempt, identical assets, SHA and notes, with resume enabled. Have the fake apply the actual PATCH body and lose the reply. Expect the first file transferred once, the second attempted twice, no early publication, one PATCH with the agreed notes, and successful readback of the published body and both assets. A fake returning the expected notes unconditionally would hide the original defect.

## Plan

1. Extend [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt). Show that dropping notes from the edit fails the published-body assertion.
2. Compare matched functional suite and check times before and after the change. Report the added fixture cost and any remaining coverage gap to [TOOL-288](TOOL-288-release-rehearsal-retrospective.md).
3. Record who checked whether the scenario catches the regression and which evidence they used.

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
