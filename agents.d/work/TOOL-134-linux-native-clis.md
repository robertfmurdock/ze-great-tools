# TOOL-134 — Release Linux x64 native CLIs

**Work card protocol: 5**

## Goal

Ship Tagger, Digger and Work Cards on the existing Ubuntu x64 runner independently of [Apple signing](TOOL-132-publish-native-macos-clis.md). Preserve the JVM, npm and library publications.

## Flow

1. The [Ubuntu build](../../.github/workflows/main.yml) fingerprints shared native and Linux production sources, process interop and the Linux file library alongside ordinary build inputs. Tagger calculates one version.
2. Run `./gradlew check -PnativeCli=linuxX64 -Pversion=<version> --no-configuration-cache` on Linux x64. The [target selector](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NativeCli.kt) preserves bare `-PnativeCli` for Apple silicon. The [CLI build](../../command-line-tools/build.gradle.kts) links executables and packages adjacent resources, then checks the native specs, SHA-256 and extracted commands against JVM installations.
3. The [release](../../build.gradle.kts) runs without the native property. Stable versions require all three Linux ZIPs and digests before tagging. The [upload loop](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) stops on the first failed upload.
4. Download `<command>-<version>-linux-x64.zip` and its `.sha256` file. Compare `sha256sum` output with the digest, extract each ZIP into its own directory and put the directory on PATH. Keep help files with the executable. Target glibc Linux x64 with /proc, GNU env and Git for repository operations.

## Constraints and acceptance evidence

Use native specs and extracted JVM comparisons on Ubuntu. Cross-compilation alone cannot verify execution. Check all six assets on the first authorized stable release. Other architectures and Windows need their own consumer evidence.

## Defect escape

The 5.11.0 example test used only valid UTF-8. [exampleReplacesMalformedUtf8AndKeepsSurroundingText](../../command-line-tools/work-cards-cli/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/cli/NativeDistributionTest.kt) inserts an invalid byte between valid text and checks the extracted command against the JVM, including the exact replacement and surrounding characters. Before the fix Linux aborted and macOS returned a read error. Both adapters now use the [shared workspace reader](../../tools/work-cards-core/src/nativeMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt).

## Plan

1. Skip the partial 5.11.1 release. Resume normal patch publication once the com.zegreatrob quota resets on 2027-01-01 or capacity is restored. Repeating the release would revisit already published coordinates.
2. Verify the published patch downloads and the malformed UTF-8 example against the tagged revision before closeout. The original 5.11.0 downloads remain available.

## Component map and test walkthrough

- **Trigger and build** — `60d68b89` added the opt-in Linux target and publication inputs in the flow above. `1ec697ec` puts the target on the monitored Build invocation. The versioned Linux check graph without dashboard tasks selects the three nativeDistributionTest tasks. Stable checks require the complete release asset set.
- **Verification** — [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) checks the host-specific digest in checksumMatchesDownload. relocatedCommandReportsReleaseVersion compares the two executables from a fresh directory with only Git on the native PATH. [RunProcessNativeTest](../../tools/git-adapter/src/nativeTest/kotlin/com/zegreatrob/tools/adapter/git/RunProcessNativeTest.kt) checks literal arguments under a PATH override and descriptor counts across repeated launches. [sharedConventionalConfigRecognizesBreakingFooterAndKeepsMetadata](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) exposed Patch instead of Major and also checks the ticket and co-author.
- **Publication** — [failedUploadStopsBeforeTheNextAsset](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) makes the first upload fail and a second one succeed if attempted. It requires task failure and exactly the first attempt. The prior implementation returned success.
- **Consumer** — See the published release evidence below. No Apple account or separately published native library was required.

## Execution log

- 2026-12-19 — The existing native tests cannot run on Ubuntu because only macosArm64 is configured. Keep native variants out of library publishing.
- 2026-12-19 — Cross-compiled with fixture version 5.8.1 and exercised Linux x64 under Docker. Git 2.39.5 lacks the existing Work Cards history option. Git 2.47.3 passed. Replaced child-side Kotlin after fork with posix_spawn after repeated launches stalled. Native regex search missed a breaking footer after a co-author. Matching at each candidate position restored the shared Digger scenario.
- 2026-12-19 — Release validation caught the JVM Work Cards checksum task clearing the native digest. Separated their output directories. Independent review found that a failed upload could be masked by the next success. The new failedUploadStopsBeforeTheNextAsset functional test reproduced it and now passes. Review also moved the Linux dependency into fingerprint selection and excluded test-only sources.
- Local evidence: the Linux x64 native suites passed (Tagger tagging cases rerun with Gradle's Git isolation variables). All 27 archive comparisons passed using the Gradle-built JVM installs and extracted Linux ZIPs in a UTF-8 Debian container. Mac test compilation passed. The Linux verification dry run includes every distribution suite, the non-native stable release graph selects validation before tagging, and validateGithubReleaseAssets found 17 files. At this point publication was still pending.
- The first run used a separate verification step. Per maintainer direction, enable the Linux target in Build and attach each extracted distribution test to its module check. A dry run of check alone had omitted those tests, while dashboardTestSummary happened to select them. Keep the publication invocation free of native variants.
- The [first Build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50508188082) passed native verification after the Gradle check had already concluded. Bring stable asset validation into check as well. Withholding the Digger digest failed the versioned root check at validateGithubReleaseAssets with that exact path.
- [5.11.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.11.0) published from `60d68b898812389739d608f055cd935f0fd9e996`. Downloaded all three ZIPs and digests, verified SHA-256 and ran the extracted commands from /tmp in Debian x64. All reported 5.11.0. Tagger calculated a snapshot, Digger produced contribution JSON and Work Cards listed the active cards. Restoring the withheld digest passed the local versioned check with 17 assets.
- Derive ZIP classifiers from the Kotlin/Native target and configure Work Cards tests through native compilations. Keep the public filenames independently specified in the archive tests. Rebuilding in place on macOS caused status 137 with a valid on-disk signature. A fresh extraction with identical bytes passed. Replace the old extracted binary before copying.
- All ten Work Cards archive tests passed on macOS ARM64 and Linux x64 with the same malformed file fixture. The checksum test independently confirmed the public ZIP names after classifier derivation changed.
- [Build 50511187116](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50511187116) showed Linux execution on the live Gradle check. Bringing the two package types together exposed Tagger and Digger JVM checksum tasks claiming the distributions directory. Reproduced all four failures locally. The CLI build now gives each ZIP task its own checksum directory. The root selects both download pairs for every command. Work Cards uses the same jvmDistZipChecksum task name as the other CLIs.
- Added jvmChecksumMatchesDownloadAlongsideNativePackage to [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt). Both package types are test inputs even without dashboard or stable publication. Hiding the JVM digest failed the new case. All 31 Linux archive tests passed with both present. The combined packaging tasks and stable 17-file validation passed locally at 5.11.1.
- [Build 50512816152](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50512816152) at `2ca670630eda9da59e4900873cae22bd3fd736e2` reported Linux tests and archive tests in the live [Gradle check](https://github.com/robertfmurdock/ze-great-tools/runs/155861294753). The combined ci-evidence summary reported 2,255 passed, zero failed or skipped. All 17 assets passed validation during Build and again in Release.
- Release stopped at releaseSonatypeStagingRepository with HTTP 400, "Publish request failed", after closing `59331990bed4c--e8b82aee-a5c7-4636-a830-48503e99fa2b`. The 5.11.1 tag resolves to the checked SHA. npm and the three CLI-related Plugin Portal markers were available. Maven Central returned 404 for work-cards-core and tagger-plugin at 5.11.1, with 5.11.0 controls returning 200. No 5.11.1 GitHub release was created. The runner retained test evidence only.
- The maintainer confirmed in Central Portal that com.zegreatrob reached its monthly release size limit. The grace period ended 2026-12-19. The namespace limit blocks new versions too. The Linux ZIPs go to GitHub and are excluded from Maven publication.
