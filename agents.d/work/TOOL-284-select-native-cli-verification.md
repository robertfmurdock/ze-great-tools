# TOOL-284 — Avoid redundant Linux release links for verified CLI origins

**Work card protocol: 8**

## Goal

Release maintainers can verify a mixed CLI release without linking fresh Linux release binaries for commands that will ship previously verified artifacts. Preserve native source checks and packaged command parity.

## Flow

1. [Planning](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) verifies the previous selection, published origin, ZIP checksums and npm integrity. Save the retained sidecars alongside the CLI record under build/planned. The [root](../../build.gradle.kts) includes both in preview approval.
2. For planned Linux checkRelease, [CLI verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) takes each command’s exact origin from that same record. Selected and unplanned commands still use fresh producers. [DownloadCliArchives](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DownloadCliArchives.kt) resolves both archives for retained commands, keyed by origin and named sidecars. Check the published listing on a miss and recheck the ZIPs against the sidecars before extraction even after cache restoration.
3. The [shared distribution suite](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) receives the selected files, launchers and package version. It checks filenames, digests, version and JVM/native parity. Dashboard still collects the same XML. The [Work Cards launcher](../../command-line-tools/work-cards-cli/src/nativeTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.kt) uses extractNative and expects the chosen version. Other native tests keep candidate version checks. The root publishes only selected downloads. npm selection and retries are unchanged.

## Constraints and acceptance evidence

- [TOOL-185](../work_completed/TOOL-185-selective-cli-publication.md#goal) explicitly excluded skipping CI verification. [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md#component-map-and-test-walkthrough) distinguishes candidate tests from executing retained binaries. Use [TOOL-208](../work_completed/TOOL-208-retained-cli-downloads.md) for prior consumer evidence. Bring any proposed reduction in coverage to RoB with the specific regression it would stop detecting.

- Compare all changed, one changed and all retained with the same candidate version and Linux target as CI. For each changed command, check the packaged executable against its JVM counterpart and verify the checksum. For retained commands show which verified artifact or prior evidence covers parity. Preserve checks affected by test-only changes.
- Keep full verification for ordinary unplanned builds and first releases. Invalid, stale or incomplete required evidence must fail safely. Never infer reuse from a missing record. Preserve distribution names, versions and retry behavior.
- Inspect the complete checkRelease graph including report producers. Record release link counts and elapsed time separately. A local graph cannot establish Linux execution time. Use normal Linux CI evidence for that claim.

## Plan

1. At the next normal mixed Linux release, compare fresh links and retained inputs with the CLI record. Check Dashboard, all parity suites and Work Cards linuxX64Test. Compare with the all-retained run below. No publication, rehearsal or push to obtain timings.
2. Close on representative Linux evidence. No measured speedup claimed from a dry run.

## Execution log

- 2026-12-23 — All three commands linked in each of five main builds. [One build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51181782707) selected all three. Runs [51214749075](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51214749075), [51222852692](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51222852692), [51244359064](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51244359064) and [51250002872](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872) verified all three origins at 5.22.2. Twelve links are candidates for avoidance. Concurrent task logs cannot establish minutes saved.
- 2026-12-26 — At `a13b4bff`, compiled changes to [Digger's distribution tests](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) or the shared [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) change test classes or runtime classpath independently of shipped inputs. Gradle must check the new inputs even for retained commands. Ordinary `jvmTest` excludes the suite. Selecting by release alone would miss new checks such as comparing contribution file bytes at a Unicode path.
- 2026-12-26 — [Linux build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51897961887/job/160454465782) ran three release links, three distribution suites and all three CLI `linuxX64Test` tasks. `checkRelease` took 9m34s. Both `cli-versions.tsv` and `cli-downloads.md` from [5.26.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.26.0) mark all three selected. No link was avoidable in that run. Mixed and retained timings remain open.

- 2026-12-26 — RoB confirmed that unchanged commands should keep their shipped versions and tests should consume them through normal Gradle inputs and caching. The existing release planner already retains unchanged commands. A retained package proves that the shipped command still works, not that today's linker would reproduce it. Preserve fresh local coverage. [5.27.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.27.0) selected all three after shared build inputs changed. This is the all-selected case only.

### 2027-01-01 — Local delivery and test walkthrough

- Before the change every distribution test and the Work Cards launcher pulled in a fresh link. Skipping test tasks would leave producer edges and lose checks on test-only edits. Switching the inputs instead preserves both paths. The existing origin lookup supplies the sidecars. Cold verification adds a release lookup and two ZIP downloads per retained command. A hit still hashes the bytes.
- [CliVerificationTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/CliVerificationTest.kt) uses the same planned publication gate with the [assignment fixture](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationAssignmentTest.kt). onlyChangedCommandsLinkButEveryPackageStillRunsThroughVerification originally observed three links in every graph. At 2.0.0 the Linux graphs now select all three, only Digger or none while retaining three distribution tests and extractions. TestKit supplies stand-in link tasks. The full repository snapshot checkRelease dry run at 9.8.7-SNAPSHOT with Linux selected included all three links, distribution tests, native tests and Dashboard. An ordinary versioned CLI graph exposed premature installJvmDist lookup. Delaying it until distribution test configuration fixed that graph.
- changedTestsUseBothRetainedPackagesAndRejectTamperingBeforeExtraction replaces only the network action with local files. It observes initial execution, an up-to-date repeat, then a cache restore while an added JVM assertion reruns against both 1.0.0 launchers. Changed proof forces a miss. Wrong bytes previously reached extraction and now leave the prior executable intact. Missing proof fails. Real Work Cards macOS package checks passed. No live GitHub download, Linux execution or complete mixed release graph observed.
- Warm focused cases took 4.33 s including TestKit startup and 2.29 s respectively (12.51 s combined after script compilation). Three dry runs isolate selection from cache hits. Five consumer builds distinguish warm reuse, changed tests, corruption and missing proof. Disabling the download task saved about half a second but could not verify cache restoration.

**Independent review** — A fresh reviewer traced Dashboard, the launcher, cache hits, CLI record and npm staging. The pre-extraction digest issue was fixed during review. The coordinator rechecked the final shared gate, local cache and missing-proof examples after the reviewer flagged their absence. No second review of those changes. Review time about a minute, token use unavailable.

- 2027-01-01 — [6.1.1](https://github.com/robertfmurdock/ze-great-tools/releases/tag/6.1.1) cli-versions.tsv retained all three at 6.1.0. [Build #1669](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53211281060/job/164780482145) logged three extractRetainedJvm tasks, all three nativeDistributionTest and linuxX64Test tasks, dashboardTestSummary and no linkReleaseExecutableLinuxX64. checkRelease took 8m49s. This establishes the all-retained path. It does not isolate time saved.
