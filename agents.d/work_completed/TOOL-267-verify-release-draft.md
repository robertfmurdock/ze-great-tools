# TOOL-267 — Recover and verify a GitHub release draft

**Work card protocol: 7**

## Goal

Let an owner finish an interrupted GitHub draft through packaged Tagger tasks without re-running registry publication. Default [upload](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) skips by name even for an empty starter.

Incubate as a compatible opt-in for the [v6 transition](../work/TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure opt-in verified upload with saved assets and an expected remote tag SHA. Start from the existing draft lifecycle. Bind the repository, release ID and tag to the attempt. Preserve the owner’s intended file hashes across invocations.
2. On a fresh runner resume the same draft using documented inputs. Enumerate all asset pages, upload only missing names and verify uploaded state and downloaded bytes. Block promotion on uncertainty.
3. After publish or a lost edit reply, read back the published tag and files. Allow the next reader to consume them only on exact agreement. Keep Tagger independent of Fingerprint file formats.

## Constraints and acceptance evidence

- Exercise packaged Tagger with a controlled gh boundary and local Git. Use the saved aggregate pair, record and proof from a signed local release. Fail the fourth transfer and restart. Observe exactly one remaining upload, one promotion and zero registry writes.
- An empty starter, same-name wrong bytes, duplicate across pages, mismatched remote SHA or changed release ID blocks promotion without deletion or overwrite. A lost successful publish response must never cause another edit. Refuse an incomplete immutable release.
- Download the published four files using the ordinary reader and verify aggregate comparison, export and next plan. Preserve unconfigured callers. No hosted publisher required.

## Outcome

[Verified draft recovery](../../tools/tagger-plugin/README.md#verify-and-resume-a-github-draft) is available as an opt-in for GitHub.com. Use a dedicated Tagger build after registry verification. The owner supplies approved files, protected storage and exclusive write access. Only advance the reader after the task succeeds. [TOOL-268](../work/TOOL-268-hosted-selective-verification.md) owns the remaining integrated adoption rehearsal.

## Execution log

- 2026-12-22 — The original tasks skipped a starter named report and returned success from publication. The existing command tests checked exact names and edit status independently. The new conflict test exercises both tasks with the same saved attempt.
- Added verified transfer, asset-only restart and readback. The interrupted signed processor release initially failed after the simulated edit succeeded but lost its reply. Checking publication and files after either edit result reconciled it without retrying the edit. The protected Fingerprint build still suppresses GitHub tasks. A dedicated build avoids pulling release or registry dependencies into the retry.
- Review with TestMints and the Gradle task guidance retained the existing Exec boundary for callers that set environment or gate tasks. Checking names or sizes alone misses the equal-length substitution. Independent review (about a minute, token count unavailable) led to pinning GitHub.com, freezing configuration on read and comparing downloads with the attempt hashes. IDEA checked both user guides. The normal conflict test reuses a configuration cache across failures (about 1.3 s in suite, suite 16.2 s versus 16.1 s previously). Per-process tests alone would miss task selection and caching. The signed rehearsal stays opt-in.

## Component map and test walkthrough

1. [TaggerExtension](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) supplies the approved commit, attempt file and resume flag to [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt). [CompositeRecoveryTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt), `processor release resumes Action and the fourth GitHub upload before the library successor retains both plugin versions`, saves the signed release evidence and uses githubReleasePublish to create a draft on the pushed tag. The [gh fixture](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/gh) fails the fourth transfer.
2. The fresh build runs validation, upload and publish only. [GithubAssetsTask](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubAssetsTask.kt) delegates unconfigured execution to Exec. [VerifiedGithubRelease](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/VerifiedGithubRelease.kt) compares identity and hashes, reads all pages and downloads by ID. Only delivery.tsv repeats and registry logs remain unchanged. [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) `conflictingDraftOrIncompletePublicationStopsWithoutWrites` checks the specific refusal and absence of writes for a starter, substituted bytes, cross-page duplicate, moved tag, replacement release, incomplete publication, changed input and different host.
3. Publication checks the full set before editing by ID and again afterward. The rehearsal requires one edit and all four published downloads despite the lost reply. [GitHubRelease](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/GitHubRelease.kt) supplies the ordinary comparison, export and successor plan. The library advances while both plugins retain their versions, then unchanged inputs produce a snapshot. This is local evidence only. Uniform and library assets still enter the reader directly.
