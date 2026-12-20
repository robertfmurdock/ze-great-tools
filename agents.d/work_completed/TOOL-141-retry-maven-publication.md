# TOOL-141 — Retry missing Maven publications from GitHub release assets

**Work card protocol: 6**

## Goal

Let a maintainer repair a published [Tools BOM](../../tools/tools-bom/build.gradle.kts) that references modules missing from Maven Central after a failed deployment. Preserve everything needed for republication in GitHub Releases and retry from those original files without rebuilding or issuing a new version. Keep asset preparation and recovery together on this card.

## Flow

1. The [root release](../../build.gradle.kts) selects the [Tools release](../../tools/build.gradle.kts) when stable publication is enabled. Its Sonatype initialization now waits for a verified GitHub draft, leaving the [comparison baseline](../selective-publication-ideas.md#comparison-baseline) with Tagger.
2. [MavenAssets](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) packages candidate coordinates from a clean local Maven repository using the same Gradle publications and signing tasks. It verifies the inventory, saves a separate maven-X.Y.Z draft, downloads by asset ID and compares source revision and SHA-256 before staging.
3. [Operator instructions](../context/GITHUB_ACTIONS_PLAYBOOK.md#maven-incident-recovery) start with previewMavenRecovery. [MavenRecovery](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenRecovery.kt) reads the original BOM, traverses POM and Gradle module references via [PublicationPayload](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) and retrieves retained versions from their original drafts. Only the BOM graph is in scope.
4. [RecoverMaven](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RecoverMaven.kt) reports each coordinate. Explicit staging clearance plus retryMaven sends verified missing bytes through a new repository managed by the existing Nexus plugin. A blocked graph stops the batch. An empty batch skips staging. The operator repeats the preview and consumer resolution after propagation.

## Constraints and acceptance evidence

- Rehearse against an isolated repository. Interrupt deployment after the BOM and one module arrive. Show a fresh consumer failing on the missing module, then resolving the intended versions after repair using only retained release files as publication inputs. Include a retained version from a prior release.
- Compare uploaded files with the original digests. Leave existing publications untouched. Repeat recovery and verify zero additional uploads. Do not rerun the full release, retag or publish to unrelated channels.
- Exercise missing or corrupt assets, conflicting remote content and uncertain deployment status. Explain what the operator can check next without attempting an unsafe upload. Distinguish deliberate omissions from failed deployment.
- Verify the GitHub asset lifecycle and Central retry restrictions before choosing the mechanism. Identify any limits an isolated rehearsal cannot prove, including pending staging operations. No live publication or incident recovery is authorized by this card.

## Outcome and test walkthrough

- An isolated 9.8.7 build with a disposable signing key exercised prepareMavenArchive across all 50 publications. The ZIP contained 1,368 versioned files including signatures and checksums, about 1.83 MB. The stable Tools dry run placed preservation before initialization and all Sonatype uploads. Retry selected only preview, staging, upload and close/release tasks.
- [MavenRecoveryTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt) interruptedReleaseRestoresOnlyMissingCurrentAndRetainedModulesOnce leaves the BOM and app in an isolated file repository and removes original build inputs. A fresh offline Gradle consumer fails on core 2.0.0 and base 1.0.0. The upload list contains exactly those files, all digests match and replay returns zero files. A second consumer resolves both plus app 2.0.0.
- refusesToRetryWhenBomWasNeverDeployed guards against starting an unpublished release. missingRetainedArchiveIdentifiesBlockedCoordinate and corruptDownloadedDraftStopsBeforeAnyCentralRequest exercise unavailable history and a changed ZIP. existingDirectoryWithNoExpectedFilesBlocksRetryAlongsideConflictAndTimeout distinguishes partial, conflicting, uncertain and absent coordinates and rejects the batch.
- Testmints and Gradle review traced assertions through the consumer and staging graph. Independent safety review (about 30 seconds, token count unavailable) prompted sidecar checks, retaining verified bytes in memory and the full first-release rollout note. A separate draft avoids changing Tagger or relying on a completed public release.
- [GitHub limits](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) allow 1,000 assets per release, each under 2 GiB. [Draft visibility](https://docs.github.com/en/rest/releases/releases) requires push access. [Central immutability](https://central.sonatype.org/publish/requirements/immutability/) rules out replacing existing versions. The file rehearsal cannot prove live draft retention, signing trust, Sonatype acceptance, propagation or concurrent staging state. No live deployment or incident action.

## Execution log

- 2026-12-19 — The maintainer chose GitHub release assets for routine comparisons and requested a separate crisis recovery path. Preparing those assets for republication and consuming them during repair belong to this same outcome. The storage layout and retry entry point remain open.

- 2026-12-19 — [TOOL-139](TOOL-139-confirmed-publication-history.md) found a tag without a GitHub release after Central failure. The new gate preserves the candidate before staging, independently of Tagger. Recovery requires operator confirmation because Central 404s alone cannot exclude pending publication.
