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

## Plan

1. Verify a hosted Ubuntu run and the first ordinary stable release. Check its revision, all six downloads and the extracted commands outside the checkout. No test release.

## Execution log

- 2026-12-19 — The existing native tests cannot run on Ubuntu because only macosArm64 is configured. Keep native variants out of library publishing.
- 2026-12-19 — Cross-compiled with fixture version 5.8.1 and exercised Linux x64 under Docker. Git 2.39.5 lacks the existing Work Cards history option. Git 2.47.3 passed. Replaced child-side Kotlin after fork with posix_spawn after repeated launches stalled. Native regex search missed a breaking footer after a co-author. Matching at each candidate position restored the shared Digger scenario.
- 2026-12-19 — Release validation caught the JVM Work Cards checksum task clearing the native digest. Separated their output directories. Independent review found that a failed upload could be masked by the next success. The new failedUploadStopsBeforeTheNextAsset functional test reproduced it and now passes. Review also moved the Linux dependency into fingerprint selection and excluded test-only sources.
- Local evidence: the Linux x64 native suites passed (Tagger tagging cases rerun with Gradle's Git isolation variables). All 27 archive comparisons passed using the Gradle-built JVM installs and extracted Linux ZIPs in a UTF-8 Debian container. Mac test compilation passed. The Linux verification dry run includes every distribution suite, the non-native stable release graph selects validation before tagging, and validateGithubReleaseAssets found 17 files. Publication remains unverified.
- The first run used a separate verification step. Per maintainer direction, enable the Linux target in Build and attach each extracted distribution test to its module check. A dry run of check alone had omitted those tests, while dashboardTestSummary happened to select them. Keep the publication invocation free of native variants.
- The [first Build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50508188082) passed native verification after the Gradle check had already concluded. Bring stable asset validation into check as well. Withholding the Digger digest failed the versioned root check at validateGithubReleaseAssets with that exact path.
