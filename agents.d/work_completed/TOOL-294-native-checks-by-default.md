# TOOL-294 — Run every check the machine supports when someone runs check

**Work card protocol: 8**

## Goal

Let a contributor trust `./gradlew check`: if it passes, everything this machine can verify has passed, with no flags to know about. RoB asked for this on 2026-12-23 after a change passed locally and [failed in CI](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51374459338) on a test his Mac could have run.

RoB confirmed on 2026-12-26 that only GitHub Actions publishes this repository. Keep the hosted publication graph separate from verification. Local checks should cover everything the host supports, even when local verification adds targets absent from published metadata.

## Flow

1. A contributor runs `./gradlew check`.
2. The build picks the native target for the host: `macosArm64` on Apple silicon, `linuxX64` on Linux x64. [NativeCli.kt](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NativeCli.kt) uses the top-level Gradle request so included builds agree on the target. Local `check` and `build` requests include qualified task paths. Explicit `-PnativeCli` still takes precedence.
3. `check` builds, extracts and compares the native CLIs with the JVM ones, and runs the native specs. On a host with no supported target, it says which checks it left out.
4. [Actions](../../.github/workflows/main.yml) requests `linuxX64` for CLI input calculation and `checkRelease`. Its publication invocations omit the target. Local publication previews also use the publication graph when run separately.

## Constraints and acceptance evidence

- On Apple silicon and Linux x64, plain local `check` runs `nativeDistributionTest` for all three CLIs and the native specs. Reproduce the escape: remove `requireFreshTags` from the [Digger fixture](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) and plain `check` must fail.
- With or without `-Pversion`, verify the exact JVM and native ZIP names and compare each download's SHA-256 with its sidecar. The extracted commands must still report the project's version.
- [TOOL-130](../work_completed/TOOL-130-native-cli-distributions.md) introduced an explicit target to keep native variants out of library publication. Keep the Maven publication guard for both explicit and host-selected targets. [TOOL-132](../work/TOOL-132-publish-native-macos-clis.md) relies on this separation.
- Report the added time for a clean and an incremental `check`. On 2026-12-23, `check` with both flags and no configuration cache took 4m50s on an Apple silicon Mac with a partly warm build. It ran 664 native tests in 45 suites that plain `check` skips. The cost of the native part alone is unmeasured.

## Defect escape

The [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) change passed every plain `check` and failed `contributionFileMatchesJvmBytesAtAUnicodePath` in CI. The same test fails on Apple silicon with `-PnativeCli=macosArm64`. Running it in plain `check` is the fix.

## Execution log

- 2026-12-26 — Both `release` and the combined release's `tag` depend on `check`. Enabling targets whenever checks run would add variants to root multiplatform metadata. The [library guard](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) blocks publishing when the flag is present. Removing it would leave those variants in the metadata. The [CLI fingerprint inputs](../../command-line-tools/build.gradle.kts) also include `NativeCli.kt` and the Linux compilation graph. Keep the flag until verification can run independently.
- 2026-12-26 — Both Digger checksum tests failed without `-Pversion` because Gradle omits `-unspecified` from ZIP names. [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) now omits it only from the expected filenames. All three CLIs passed `nativeDistributionTest` with `-PnativeCli=macosArm64`, both unversioned and with `-Pversion=9.9.9-SNAPSHOT`. Plain `check` still skips native verification.
- A second agent reviewed both sets of filenames, checksum comparisons and unchanged `--version` assertions and found no actionable issues. The review included no independent platform run.
- 2026-12-26 — With publication confined to Actions, local checks can use normal Kotlin targets without a second build. Before the change a Mac dry run scheduled 47 check tasks and no native distribution or native test tasks. The same dry run now schedules the same 47 check tasks plus three distribution suites and 19 native test tasks, each once. `NativeCliTest` covers supported and unsupported Kotlin/Native hosts, qualified checks, standalone preview and the Actions split. Task abbreviations and indirect dependencies do not opt into host selection. Keep explicit targets for release preparation. Changes to `NativeCli.kt` are fingerprint inputs for all three CLIs, so the next release may rebuild all three.
- **Independent review** — A second agent reviewed target selection against the Actions workflow and found no changes to hosted publication targets. Static review only. The hosted outcome still needs confirmation.
- 2026-12-26 — Plain Apple silicon `check` passed with 644 native cases and 31 distribution cases across all three rebuilt CLI archives. The partly warm run took about six minutes and the immediate incremental run finished within six seconds. These are whole-build observations, not isolated overhead. Kotlin/Native printed cached object warnings. No tests in those reports failed or skipped.
- RoB asked to leave host detection to KMP. Kotlin/Native supplies `HostManager.hostOrNull`. The repository selects only its two runnable CLI packages from that result. Cross-compilation support alone does not let the test launcher run a foreign binary.
- 2026-12-26 — [Hosted run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51960373066/job/160652026979) passed on `b316ea8f`. Each CLI linked for Linux and ran `linuxX64Test` and `nativeDistributionTest`. The 228 publication fingerprint entries in [5.27.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.27.0) match [5.26.1](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.26.1) by project, publication, coordinates, extension and classifier, excluding version. No extra native publications. Registry delivery remained deferred for Central and Portal.

- 2026-12-26 — At `82724c21` on Apple silicon, ran `./gradlew clean` separately before each pair. Combining clean and verification in one request let included build logic compile before clean deleted its outputs. Discarded that run and one run with an archive link in transition. Kept the build cache warm and disabled configuration caching on both measured pairs. The abbreviated `chec` control selected the same 47 check tasks without native work and took 47 s, then 3 s. Full `check` took 103 s, then 6 s. Observed differences of 56 s and 3 s include configuration and scheduling. One pair each, control first. All three release links and distribution tests were cache hits on the clean native run. This does not estimate cold compilation.
- Removing only `requireFreshTags` from the Digger fixture made plain `./gradlew check -q --console=plain` fail at the empty stderr assertion with `WARNING: requireFreshTags is not set`. Restored the fixture and forced each distribution task with `--rerun` on macosArm64. All 31 cases passed. Native reports showed 644 passing cases. Eleven additional native test tasks had no test sources.

## Outcome

Contributors can use [plain check](../context/GRADLE_PLAYBOOK.md#let-gradle-schedule-the-work) without a target flag. Use a separate invocation for publication. The ordinary suite excludes the intentionally manual [release rehearsal](../work/TOOL-288-release-rehearsal-retrospective.md). No other flag-gated ordinary suite surfaced in review.

### Component map and test walkthrough

1. **Local check.** In `b316ea8f` the [root build](../../build.gradle.kts) and included builds use the same selection. [NativeCliTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NativeCliTest.kt) checks runnable and unsupported hosts in `localCheckSelectsOnlyRunnableTargets`, and scoped requests versus previews in `scopedChecksUseTheHostWhilePreviewUsesPublicationTargets`. The Digger fault above proves the distribution suite reaches `contributionFileMatchesJvmBytesAtAUnicodePath` on ordinary check.
2. **Packages.** [CLI verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) supplies extracted commands and archives. In `cc5d34b3` the shared spec aligned unversioned filenames. `checksumMatchesDownload` and `jvmChecksumMatchesDownloadAlongsideNativePackage` read each expected filename and compare its bytes with its sidecar. `relocatedCommandReportsReleaseVersion` checks JVM parity and the exact version even when the filename omits it.
3. **Publication.** `actionsSelectsNativeOnlyWhenRequestedByTheWorkflow` protects the Actions split. The library guard covers both ways to enable native targets. The hosted result above exercises explicit Linux selection. Automatic local Linux selection has selector coverage only.

**Independent review** — Earlier reviewers checked archive names and hosted selection. A fresh read-only agent reviewed the final wiring and assertions. It flagged a limit outside plain check. A local stable-version check requires Linux release files, but only explicit `-PnativeCli=linuxX64` declares their producer dependency. Automatic Linux selection alone does not guarantee validation order. Use the explicit target for release preparation as Actions does. No stable local release run or change to release wiring. The reviewer did not rerun the measurements.
