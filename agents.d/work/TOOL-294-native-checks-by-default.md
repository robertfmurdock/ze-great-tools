# TOOL-294 — Run every check the machine supports when someone runs check

**Work card protocol: 8**

## Goal

Let a contributor trust `./gradlew check`: if it passes, everything this machine can verify has passed, with no flags to know about. Today the native CLI checks run only with `-PnativeCli`, and `check` says nothing about skipping them. RoB asked for this on 2026-12-23 after a change passed locally and [failed in CI](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51374459338) on a test his Mac could have run.

Compatibility: published artifacts, their metadata and release fingerprints stay the same whichever machine builds them. `-PnativeCli` is internal to this repository, so removing it breaks no consumer.

## Flow

1. A contributor runs `./gradlew check`.
2. The build picks the native target for the host: `macosArm64` on Apple silicon, `linuxX64` on Linux x64. [NativeCli.kt](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NativeCli.kt) makes that choice from the flag today.
3. `check` builds, extracts and compares the native CLIs with the JVM ones, and runs the native specs. On a host with no supported target, it says which checks it left out.
4. CI runs the same `check` on Linux without passing a target.

## Constraints and acceptance evidence

- On Apple silicon and in Linux CI, plain `check` runs `nativeDistributionTest` for all three CLIs and the native specs. Reproduce the escape: remove `requireFreshTags` from the [Digger fixture](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) and plain `check` must fail.
- With or without `-Pversion`, verify the exact JVM and native ZIP names and compare each download's SHA-256 with its sidecar. The extracted commands must still report the project's version.
- Why the flag exists: a native target changes the Kotlin Multiplatform module graph, so it can add publications and change metadata. [TOOL-130](../work_completed/TOOL-130-native-cli-distributions.md) made it opt-in, and CI publishes libraries without it. Compare the published files and release fingerprints from macOS and Linux with today's, and expect no difference. [TOOL-132](TOOL-132-publish-native-macos-clis.md) relies on keeping native targets out of library publication.
- Report the added time for a clean and an incremental `check`. On 2026-12-23, `check` with both flags and no configuration cache took 4m50s on an Apple silicon Mac with a partly warm build. It ran 664 native tests in 45 suites that plain `check` skips. The cost of the native part alone is unmeasured.

## Defect escape

The [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) change passed every plain `check` and failed `contributionFileMatchesJvmBytesAtAUnicodePath` in CI. The same test fails on Apple silicon with `-PnativeCli=macosArm64`. Running it in plain `check` is the fix.

## Plan

1. Evaluate an isolated host verification build with separate outputs. Measure the extra configuration and compilation cost against today's opt-in run. Show RoB the cost and publication comparisons before choosing a default.
2. Once the graphs are safely separated, make host verification the default. Include the Work Cards native Git dependency and launcher, which still check the property directly. Remove `-PnativeCli` from [CI](../../.github/workflows/main.yml) and the [playbooks](../context/GITHUB_ACTIONS_PLAYBOOK.md), and delete the property.
3. Look for other checks that need a flag and pass silently without it.
4. Have a second reviewer check the host coverage and compare publication metadata and release fingerprints on both platforms.

## Execution log

- 2026-12-26 — Both `release` and the combined release's `tag` depend on `check`. Enabling targets whenever checks run would add variants to root multiplatform metadata. The [library guard](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) blocks publishing when the flag is present. Removing it would leave those variants in the metadata. The [CLI fingerprint inputs](../../command-line-tools/build.gradle.kts) also include `NativeCli.kt` and the Linux compilation graph. Keep the flag until verification can run independently.
- 2026-12-26 — Both Digger checksum tests failed without `-Pversion` because Gradle omits `-unspecified` from ZIP names. [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) now omits it only from the expected filenames. All three CLIs passed `nativeDistributionTest` with `-PnativeCli=macosArm64`, both unversioned and with `-Pversion=9.9.9-SNAPSHOT`. Plain `check` still skips native verification.
- A second agent reviewed both sets of filenames, checksum comparisons and unchanged `--version` assertions and found no actionable issues. The review included no independent platform run.
