# TOOL-284 — Avoid redundant Linux release links for verified CLI origins

**Work card protocol: 7**

## Goal

Release maintainers can verify a mixed CLI release without linking fresh Linux release binaries for commands that will ship previously verified artifacts. Preserve native source checks and packaged command parity.

## Flow

[Publication planning](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) compares command fingerprints and verifies retained downloads and npm integrity. The [root downloads](../../build.gradle.kts) use the selection, but [CLI check](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) schedules every nativeDistributionTest. Each consumes a [release executable](../../command-line-tools/build.gradle.kts). Apply the validated plan consistently through verification, Dashboard collection and release asset selection.

## Constraints and acceptance evidence

- [TOOL-185](../work_completed/TOOL-185-selective-cli-publication.md#goal) explicitly excluded skipping CI verification. [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md#component-map-and-test-walkthrough) distinguishes candidate tests from executing retained binaries. Use [TOOL-208](../work_completed/TOOL-208-retained-cli-downloads.md) for prior consumer evidence. Bring any proposed reduction in coverage to RoB with the specific regression it would stop detecting.

- Compare all changed, one changed and all retained with the same candidate version and Linux target as CI. For each changed command, check the packaged executable against its JVM counterpart and verify the checksum. For retained commands show which verified artifact or prior evidence covers parity. Preserve checks affected by test-only changes.
- Keep full verification for ordinary unplanned builds and first releases. Invalid, stale or incomplete required evidence must fail safely. Never infer reuse from a missing record. Preserve distribution names, versions and retry behavior.
- Inspect the complete checkRelease graph including report producers. Record release link counts and elapsed time separately. A local graph cannot establish Linux execution time. Use normal Linux CI evidence for that claim.

## Plan

1. Trace all paths to the Linux release linker, including report collection. Identify when changed verification inputs require fresh execution against retained artifacts.
2. Use the existing per-command decision across those paths. Deliver selection, fallback and parity checks together, then verify the next release step consumes the same origins.

## Execution log

- 2026-12-23 — All three commands linked in each of five main builds. [One build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51181782707) selected all three. Runs [51214749075](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51214749075), [51222852692](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51222852692), [51244359064](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51244359064) and [51250002872](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872) verified all three origins at 5.22.2. Twelve links are candidates for avoidance. Concurrent task logs cannot establish minutes saved.
