# TOOL-272 — Replace custom release orchestration with Tagger and Fingerprint

**Work card protocol: 7**

## Goal

Give Tools maintainers a smaller stable release path by using plugin features for shared work. Preserve snapshots, the immutable GitHub release, mixed-version records, notes, publication pause, credentials and independent retries.

## Flow

The [workflow](../../.github/workflows/main.yml) compares a baseline, calculates a version, plans and stages candidates, publishes a verified draft and distributes by channel. Trace each handoff against plugin support and remove duplicative orchestration.

## Constraints and acceptance evidence

Use existing local rehearsals, representative CLI reads, task graphs and root check. No live writes. Check failure ordering, payload identity, retries and recurring cost. Identify remaining work by contract.

## Outcome

The [workflow](../../.github/workflows/main.yml) drops a download step. The [root build](../../build.gradle.kts) reuses Fingerprint's comparison task and hands verification and notes to Tagger. Together with [distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) this removes 41 lines and adds 16 outside the public plugins. No additional Gradle request. Shared implementation and tests grew.

Two distinct gaps remain for [Maven planning](../work/TOOL-273-fingerprint-tools-planning.md) and [delivery from published archives](../work/TOOL-274-fingerprint-tools-distribution.md). Tools retains history, preview receipts, CLI and Dashboard selection, GitHub-first distribution and per-origin retries. No hosted migration or change to [January defaults](../work/TOOL-156-january-major-removals.md).

## Component map and test walkthrough

1. Baseline — [ReleaseComparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) reuses GitHubRelease for the additional record. In [ReleaseComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt), onlyNonMatchesStageExtraAssetsAndDiscardInterruptedDownloads verifies no extra request on match and a complete retry after partial transfer. failedProducerLeavesMatchingStaleDigestUnavailable checks one request for a file also needed by a report. A nonmatching snapshot can now fetch one extra record. The workflow still confirms the listing and Tools rejects incomplete transfers.
2. Planning — The built-in comparePublicationFingerprints report feeds previewPublication. A disposable checkout staged GitHub 5.23.0, prepared 9.9.8 with Linux CLI inputs and generated the mixed record. The final preview selected 5 Central and 3 Portal entries and retained 45 and 4 respectively. checkRelease and releaseAndDistribute dry runs passed. Missing GITHUB_SHA stopped configuration. Snapshot dry run selected both included releases.
3. Promotion — [Tools notes](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) retain Central and Dashboard plan checks. [PublicationVersionsTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationVersionsTest.kt) releasePagePreservesCliNotesAndLinksTheRecordedDashboardRequest checks selected and retained links. [GithubAssetsTask](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubAssetsTask.kt) passes notes and digest requirements to [verified publication](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/VerifiedGithubRelease.kt). [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) conflictingDraftOrIncompletePublicationStopsWithoutWrites checks missing and wrong digests with matching bytes, altered notes, unexpected published text and no writes.
4. Recovery — [CompositeRecoveryTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt) “each release resumes the fourth GitHub upload and the library successor retains both plugin versions after Action recovery” checks one notes-bearing promotion per version, matching asset reads across the lost reply and no repeated registry writes. Its services are local. All 12 assets in the real 5.23.0 listing supplied digests and a read-only download of central.zip matched. Tagger now reads every asset before and after promotion. Runner cost and live writes remain unverified.

## Execution log

- 2026-12-22 — RoB requested adoption after [TOOL-271](../work_completed/TOOL-271-dogfood-major-defaults.md).
- New compatible opt-ins let Tools preserve its notes and hash contract. The initial rehearsal observed a promotion without the notes field. The original byte check alone permitted a missing listing digest. Fingerprint requested the same report twice when it was also named as the additional asset. Each failure was reproduced and corrected.
- Gradle and TestMints review — Kept the real TestKit handoffs to check configuration reuse, per-command downloads and fresh-runner promotion. The extended refusal case took 6.3 s and the comparison retry 0.4 s. The separate signed rehearsal took 60.3 s within TOOL-271's observed range. No new test task on push. Independent review identified the digest and early SHA gates plus duplicate requests and notes coverage in about a minute. Token count unavailable. IDEA found no guide issues or workflow errors.
