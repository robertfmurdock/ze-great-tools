# TOOL-141 — Retry missing Maven publications from GitHub release assets

**Work card protocol: 6**

## Goal

Let a maintainer repair a published [Tools BOM](../../tools/tools-bom/build.gradle.kts) that references modules missing from Maven Central after a failed deployment. Preserve everything needed for republication in GitHub Releases and retry from those original files without rebuilding or issuing a new version. Keep asset preparation and recovery together on this card.

## Flow

1. The [root release](../../build.gradle.kts) prepares the complete stable GitHub release. [Tools](../../tools/build.gradle.kts) and [MavenAssets](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) prepare the signed archive from candidate publications when applicable. [CLI packages](../../command-line-tools/build.gradle.kts) and the [Dashboard binary](../../tools-plugins/dashboard-test-summary/build.gradle.kts) accompany the plan and consumer downloads. Verify asset digests before publishing the Tagger draft.
2. The [workflow](../../.github/workflows/main.yml) stages each destination independently. [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) verifies the published tag, revision and downloaded files. npm consumes tarballs. Portal publishers check implementation JARs. [RecoverMaven](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RecoverMaven.kt) supplies the original signed bytes to Nexus staging.
3. [DistributionHistory](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt) reads GitHub statuses for the origins in the previous release record. [PreviewPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) checks retained decisions against channel evidence separately from the [comparison baseline](../selective-publication-ideas.md#comparison-baseline).
4. [Recovery](../context/GITHUB_ACTIONS_PLAYBOOK.md#maven-incident-recovery) supports the full deployment or one BOM graph. [MavenRecovery](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenRecovery.kt) follows POM and module references via [PublicationPayload](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt). A missing retained coordinate comes from its original published release. Block partial, conflicting and uncertain content. Resolve from a fresh consumer after propagation.

## Constraints and acceptance evidence

- Rehearse against an isolated repository. Interrupt deployment after the BOM and one module arrive. Show a fresh consumer failing on the missing module, then resolving the intended versions after repair using only retained release files as publication inputs. Include a retained version from a prior release.
- Compare uploaded files with the original digests. Leave existing publications untouched. Repeat recovery and verify zero additional uploads. Do not rerun the full release, retag or publish to unrelated channels.
- Exercise missing or corrupt assets, conflicting remote content and uncertain deployment status. Explain what the operator can check next without attempting an unsafe upload. Distinguish deliberate omissions from failed deployment.
- Verify the GitHub asset lifecycle and Central retry restrictions before choosing the mechanism. Identify any limits an isolated rehearsal cannot prove, including pending staging operations. No live publication or incident recovery is authorized by this card.

## Outcome and test walkthrough

- An isolated 9.8.7 build with a disposable signing key exercised prepareMavenArchive across all 50 publications. The ZIP contained 1,368 versioned files including signatures and checksums, about 1.83 MB. Stable root dry runs during the pause and with a January 1 clock selected no registry uploads. The latter selected all 50 local mirror publications. Snapshot still selected 50 Sonatype uploads. A staged fixture selected six Tools Portal publishers. The CLI tarballs contained versioned npm package metadata.
- [MavenRecoveryTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt) interruptedReleaseRestoresOnlyMissingCurrentAndRetainedModulesOnce leaves the BOM and app in an isolated file repository and removes original build inputs. A fresh offline Gradle consumer fails on core 2.0.0 and base 1.0.0. The upload list contains exactly those files, all digests match and replay returns zero files. A second consumer resolves both plus app 2.0.0.
- refusesToRetryWhenBomWasNeverDeployed guards against starting an unpublished release. missingRetainedArchiveIdentifiesBlockedCoordinate and corruptDownloadedReleaseStopsBeforeAnyCentralRequest exercise unavailable history and a changed ZIP. existingDirectoryWithNoExpectedFilesBlocksRetryAlongsideConflictAndTimeout distinguishes partial, conflicting, uncertain and absent coordinates and rejects the batch.
- onlyPublishedMatchingTagCanSupplyCentralAmongOtherAssets rejects a draft and wrong tag. freshDeliveryUsesArchiveWithoutRegistryReadsAndPendingAttemptBlocksReplay checks a fresh submission and interrupted replay. clearedRetryIncludesMissingBomAndNonBomPublicationsButSkipsDeliveredFiles verifies broader repair.
- [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) selectedLibraryAndRetainedPluginDoNotRequireEachOthersArchives checks independent asset selection. missingPublisherCannotConfirmSelectedPortalVersion blocks false success. [PublicationPreviewTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) unconfirmedRetentionBlocksPlanningWithoutRepublishingUnchangedModules checks that a published tag with failed delivery leaves no usable plan.
- Testmints, Gradle and whole-change review retained the existing Nexus and Portal publishers. Independent review prompted per-channel staging and exact selected publisher checks (about a minute, token count unavailable). The earlier review prompted sidecar checks and keeping verified bytes in memory.
- [GitHub limits](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) allow 1,000 assets under 2 GiB each. [Central immutability](https://central.sonatype.org/publish/requirements/immutability/) rules out replacing published versions. Local evidence cannot prove production permissions, release immutability settings, registry acceptance, propagation or concurrent staging state. No live publication or recovery.

## Execution log

- 2026-12-19 — The maintainer chose GitHub release assets for routine comparisons and requested a separate crisis recovery path. Preparing those assets for republication and consuming them during repair belong to this same outcome. The storage layout and retry entry point remain open.

- 2026-12-19 — [TOOL-139](TOOL-139-confirmed-publication-history.md) found a tag without a GitHub release after Central failure. The new gate preserves the candidate before staging, independently of Tagger. Recovery requires operator confirmation because Central 404s alone cannot exclude pending publication.
- 2026-12-19 — Reopened after ebc0afab. The maintainer chose one canonical published GitHub release before independent distribution. Removed the separate draft and moved registry steps out of stable release. In response to quota concerns, unknown channel results block retention instead of forcing extra publications. Only an explicitly cleared reconciliation probes Central for missing files.
