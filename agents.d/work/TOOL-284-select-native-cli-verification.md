# TOOL-284 — Avoid redundant Linux release links for verified CLI origins

**Work card protocol: 8**

## Goal

Release maintainers can verify a mixed CLI release without linking fresh Linux release binaries for commands that will ship previously verified artifacts. Preserve native source checks and packaged command parity.

## Flow

1. [Publication planning](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) compares shipped inputs. For retained commands it checks origin records, ZIP metadata against checksum files and npm integrity. It never executes either ZIP.
2. [Root checkRelease](../../build.gradle.kts) reaches every `nativeDistributionTest` through [CLI check](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) and independently through `dashboardTestSummary`. [Dashboard](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) aggregates build and project counts from XML directories built by enabled tests. Stable release asset validation also requests the tests for selected Linux downloads.
3. Each distribution test needs the native ZIP, checksum and extraction plus the JVM installation, ZIP and checksum. [nativeZip](../../command-line-tools/build.gradle.kts) takes the release link task's output. Removing one caller leaves others, and skipping test execution still schedules its producers.
4. [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) also wires `extractNative` into `linuxX64Test`. Its [native test runner](../../command-line-tools/work-cards-cli/src/nativeTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.kt) launches that executable for common tests such as `references`. Keeping this launcher on the candidate requires one release link even when all commands are retained.

## Constraints and acceptance evidence

- [TOOL-185](../work_completed/TOOL-185-selective-cli-publication.md#goal) explicitly excluded skipping CI verification. [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md#component-map-and-test-walkthrough) distinguishes candidate tests from executing retained binaries. Use [TOOL-208](../work_completed/TOOL-208-retained-cli-downloads.md) for prior consumer evidence. Bring any proposed reduction in coverage to RoB with the specific regression it would stop detecting.

- Compare all changed, one changed and all retained with the same candidate version and Linux target as CI. For each changed command, check the packaged executable against its JVM counterpart and verify the checksum. For retained commands show which verified artifact or prior evidence covers parity. Preserve checks affected by test-only changes.
- Keep full verification for ordinary unplanned builds and first releases. Invalid, stale or incomplete required evidence must fail safely. Never infer reuse from a missing record. Preserve distribution names, versions and retry behavior.
- Inspect the complete checkRelease graph including report producers. Record release link counts and elapsed time separately. A local graph cannot establish Linux execution time. Use normal Linux CI evidence for that claim.

## Plan

1. Ask RoB whether retained commands may lose the candidate rebuild check. A broken release linker or missing packaged help in a fresh build could go undetected while the previous package still works. Include the Work Cards native launcher in that decision.
2. If approved, keep the tests enabled and supply verified origin ZIPs for both platforms on retained commands. Verify downloaded bytes, extract separately and use the origin version for package assertions. Update the archive paths in the shared tests and the Work Cards launcher input together. Keep native source tests and candidate checks for selected commands. Verify the next release step consumes the same origins.
3. Before closeout, have an independent reviewer check test-only changes and the mixed graph, including Dashboard and the Work Cards launcher.

## Execution log

- 2026-12-23 — All three commands linked in each of five main builds. [One build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51181782707) selected all three. Runs [51214749075](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51214749075), [51222852692](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51222852692), [51244359064](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51244359064) and [51250002872](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872) verified all three origins at 5.22.2. Twelve links are candidates for avoidance. Concurrent task logs cannot establish minutes saved.
- 2026-12-26 — At `a13b4bff`, compiled changes to [Digger's distribution tests](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) or the shared [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) change test classes or runtime classpath independently of shipped inputs. Gradle must check the new inputs even for retained commands. Ordinary `jvmTest` excludes the suite. Selecting by release alone would miss new checks such as comparing contribution file bytes at a Unicode path.
- 2026-12-26 — [Linux build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51897961887/job/160454465782) ran three release links, three distribution suites and all three CLI `linuxX64Test` tasks. `checkRelease` took 9m34s. Both `cli-versions.tsv` and `cli-downloads.md` from [5.26.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.26.0) mark all three selected. No link was avoidable in that run. Mixed and retained timings remain open.
