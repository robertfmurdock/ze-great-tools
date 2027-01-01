# TOOL-334 — Verify draft notes survive an interrupted publication

**Work card protocol: 8**

## Goal

Give Tagger maintainers a routine check that retrying an interrupted draft publishes the agreed release notes exactly once.

## Flow

A fresh Tagger project resumes the saved attempt through `githubReleasePublish`. GitHub accepts the edit but loses the reply. Tagger reads back the published assets and notes.

## Constraints and acceptance evidence

Add a sibling to `conflictingDraftOrIncompletePublicationStopsWithoutWrites` in AdditionalTasksFunctionalTest. Reuse its verified release settings and local GitHub responses. `failedEditConfirmedPublished` exercises the ordinary edit path and skips upload. Interrupt the last of two uploads, then run `githubReleasePublish` in a fresh project with only the saved attempt, identical assets, SHA and notes, with resume enabled. Have the fake apply the actual PATCH body and lose the reply. Expect the first file transferred once, the second attempted twice, no early publication, one PATCH with the agreed notes, and successful readback of the published body and both assets. A fake returning the expected notes unconditionally would hide the original defect.

## Outcome and component map

The [Tagger suite](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) now exercises interruptedDraftResumesOnlyMissingUploadAndConfirmsPublishedNotesAfterLostReply in ordinary functionalTest. The two projects use the same verified settings as the refusal case. Only the attempt crosses projects. The local GitHub command stores actual upload bytes, applies the PATCH body and loses the response.

### Test walkthrough

The upload task fails with only report and archive attempts recorded. The fresh retry adds just the missing archive and one edit containing the agreed notes. Published reads must include both files and that body. Removing the sender’s body produced “Different GitHub release notes for 1.2.3”. The earlier refusal test never edited the draft, and failedEditConfirmedPublished skipped transfer. Two TestKit requests and a single-line fake cover the interrupted handoff. They leave multi-release registry and draft coordination to the optional path.

**Independent review** — The coordinator reviewed the fault and passing diff. A fresh reviewer checked the combined fixtures and assertions. No changes requested here. See [timings and gaps](TOOL-288-release-rehearsal-retrospective.md#feedback-time).

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
