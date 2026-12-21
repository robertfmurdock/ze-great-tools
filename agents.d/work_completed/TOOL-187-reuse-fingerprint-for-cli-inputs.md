# TOOL-187 — Reuse Fingerprint for CLI inputs and remove duplicate hashing

**Work card protocol: 6**

## Goal

A maintainer can tell which shipped inputs changed for each command and why, without maintaining a second fingerprint implementation in this build. Reuse existing Fingerprint capabilities first. Move generally useful missing behavior into the plugin where a caller outside this repository can use it. Finish by migrating the CLI build and deleting the redundant path.

## Flow

1. Linux check runs [cliReleaseInputs](../../command-line-tools/build.gradle.kts). The build selects the command's main files and the distinct local projects in its JVM, JS and Linux graphs. Sync stages external artifacts under their configuration names. WriteProperties records the toolchain. This preserves target membership and raw bytes, including when the same file occurs in two graphs.
2. One existing [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) per command reads these as repository-relative sources before version substitution. Its version input is the fixed input schema, independent of the plugin JAR's candidate version. The task writes the digest and per-file manifest together. The collector adds the candidate header and command names. See [diagnosis](../context/GRADLE_PLAYBOOK.md#diagnosing-cli-selection).
3. [Prepared preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) reads that TSV without native targets. [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) validates the candidate and release records, selects commands and checks retained origins. [TOOL-185](TOOL-185-selective-cli-publication.md) describes the downstream release and recovery paths.

## Constraints and acceptance evidence

- **Reuse first.** Try the current task inputs and ownership model against a shared input and a command-only input that currently lands under `@build`. Distinguish the Gradle project producing a file from the consumers that ship it. Record the smallest gap with an observable example. A new DSL or named grouping feature needs evidence that existing APIs cannot express the use case.
- **Independent consumer.** Demonstrate any new supported surface through the plugin in a small unrelated Gradle build with two consumers, one shared dependency and a private resource. Require correct attribution and a useful explanation without this repository's layout, Kotlin targets, command names, release files or credentials. Keep the [public API boundary](../context/TOOL_DESIGN.md#supported-api-boundaries) narrow. If existing APIs suffice, use them directly.
- **Equivalence and cleanup.** Compare old and new decisions on the same inputs during development. Candidate version alone and checkout relocation leave all commands unchanged. A Digger guide or Digger CLI native-only edit affects only Digger. A shared runtime change affects every actual consumer. Exercise a resolved external dependency, launcher, toolchain and packaging change. Explain discrepancies, including unnecessary advances. Remove the parallel digest loop, redundant discovery and any temporary comparison wiring once verified. Identify what remains local and why.
- **Release safety.** Rehearse Linux verification with explicit version and `-PnativeCli=linuxX64`, followed by stable planning without native targets. Check the aggregate snapshot shortcut, existing project and Maven reports, and full, mixed and empty selection through two consecutive skips. Use a saved TOOL-185 record. Preserve comparable evidence or explicitly handle a format change with a safe, explained baseline transition. Missing or incompatible evidence must never silently authorize reuse. Check that ordinary builds do not acquire new platform or publication prerequisites.
- Use staged fixtures and dry runs for release effects. Run the repository check and verify Gradle configuration cache reuse. If a plugin change is needed, show how the repository consumes it from a clean checkout without requiring an unpublished plugin version.

## Outcome and review

Reused the existing plugin through the composite build. No new DSL, plugin publication or second digest implementation. The CLI build owns the repository layout, target set, packaging files and pre-substitution policy. A single flattened classpath would lose target membership. Staging costs about 53 MiB for the three commands on Linux verification only. Fingerprint now skips debug formatting when no dump is requested. The same inputs produced identical hashes before and after that optimization.

[DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) covers the handoff after the Gradle checks below.

- legacyCliHashesCannotAuthorizeReuseEvenWhenTheyMatch uses the saved 9.9.5 record and identical hashes. It selected nothing before the fix and now selects all three. onlyChangedDiggerNeedsANewTarballAfterTwoSkippedReleases preserves two origins and selects Digger after two skips. unchangedReleaseLinksToOriginalChecksumsAndRequiresNoNpmDownloads checks empty staging.
- legacyOriginCannotBackACurrentRecordWithTheSameHash rejects an incompatible origin despite matching bytes and available downloads. githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered checks v2 recovery and checksum rejection. retryUsesOnlyVerifiedSelectedTarballsEvenIfAStalePackageRemains still exercises v1 retry.
- Testmints, Gradle and whole-change review checked the graph, cache inputs, format transition and recovery. Independent review caught the legacy origin gap (elapsed time and tokens unavailable). Both new tests took under 5 ms each in the focused suite.

## Execution log

- 2026-12-20 — RoB requested cleanup after TOOL-185 introduced separate per-command hashing. Existing file inputs and ownership tracking are candidates for reuse. Whether a public extension is needed remains open.
- 2026-12-20 — The default project report grouped native Launcher.kt under @build. A standalone Gradle fixture using the bootstrap plugin showed that a private resource changed only east while shared.jar changed east and west. Separate task manifests explained both. No public extension needed.
- 2026-12-20 — Ran both algorithms in a temporary checkout. Digger guide, native launcher, JS launcher and an added resolved JVM snakeyaml-2.5.jar each affected Digger alone. A shared cli-tools source, changed Java version property and NpmCliPlugin.kt comment affected all three. The comment illustrates conservative packaging invalidation. Changing 9.9.6 to 9.9.7 affected none. Removed comparison wiring and matched all final hashes in a relocated checkout with the build cache disabled.
- 2026-12-20 — Linux check dry run selected all three distribution tests and CLI collection. Executed linuxX64 input collection at 9.9.6 on macOS ARM and verified configuration cache reuse. Ran saveCandidateFingerprints, first-release prepared preview, version generation and releaseAndDistribute dry run without native targets. Aggregate matched and project and Maven comparisons reported unchanged against saved candidate files. No Linux execution, publication or live origin verification.
