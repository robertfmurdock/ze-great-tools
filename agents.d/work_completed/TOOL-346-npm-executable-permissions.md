# TOOL-346 — Preserve npm executable permission changes

**Work card protocol: 8**

## Goal

Let Gradle consumers detect and deliver npm packages when executable permission bits change, including changes to group
or other execute access. Preserve normalized version handling and explicit manifest exclusions.
Track [#440](https://github.com/robertfmurdock/ze-great-tools/issues/440).

## Flow

A package tarball enters the normalized manifest and Fingerprint comparison. Comparison reports changed paths when any
execute bit changes. Selective delivery uses that comparison and submits the approved archive. Preserve archive layout
and content checks, generated version exclusions and caller-selected manifest exclusions.

## Constraints and acceptance evidence

- Reproduce regular-file transitions `0755` to `0744` as changed and `0755` to `0644` as changed. Include a
  no-mode-change control and preserve package `bin` behavior.
- Verify normalized manifests retain all three execute bits for packed regular files without counting ownership,
  timestamps or unrelated mode metadata.
- Exercise comparison-only behavior and `CHANGES` delivery through the controlled npm registry. Assert a permission-only
  change selects the candidate, while unchanged permissions retain latest. Comparison makes no writes. Delivery submits
  the exact approved archive only after preflight.
- Preserve generated version normalization and explicit field exclusions. Inspect npm tar output so the test proves
  packed file mode, not only source filesystem mode.

## Defect escape

The last available passing local plugin reports (2027-01-02 00:29 UTC) covered 0644 to 0755. Both the fixture and
reader reduced permissions to a Boolean, so that test could never distinguish two nonzero masks. The expanded
comparison first reported only README.md and bin/run, missing all four partial losses.

## Outcome

The [npm guide](../../tools/npm-package-plugin/README.md#choose-what-counts) describes the packed permissions that
select a release. No caller configuration changes. No public publication.

**Component map and test walkthrough**

- [compareNpmPackages](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/NpmPackagePlugin.kt)
  compares [regular files](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/PackageManifest.kt)
  by masked mode and normalized digest. Fingerprint gets the existing executable and sha256 fields in their original
  order plus partialExecuteBits only for mixed permissions. In
  [NpmPackagePluginTest](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmPackagePluginTest.kt),
  reportsContentAndEachExecuteBitChangeButIgnoresReadWriteAndReleaseVersion checks serialized entries and exact paths.
  standaloneManifestSurvivesRepackingAndNestedObjectReordering varies owner and timestamp.
  changedDevDependenciesCountUnlessExplicitlyExcluded checks both exclusion settings.
- [Registry comparison](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/NpmRegistry.kt)
  uses the same files after integrity verification.
  [CHANGES](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/NpmDelivery.kt) checks the target,
  compares, submits the approved bytes and verifies acceptance. In
  [NpmRegistryTest](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmRegistryTest.kt),
  losingGroupAndOtherExecuteOnThePackedRuntimeSelectsAndDeliversOnlyTheApprovedArchive checks GETs, selected path
  and version, requests at submission, exact bytes and final verification. unchangedApprovedPackageRetainsTheActualNpmVersion
  keeps latest without submitting for identical 0744 files. executableChangeSelectsTheSharedVersionWhileHonoringMetadataExclusions
  keeps excluded devDependencies out of the changed paths.

**Independent review** — No separate reviewer. A fixture could accidentally test npm’s bin normalization instead of
a permission change. The test reads both packed headers and requires the bin to stay 0755 while runtime.js moves
from 0755 to 0744. Restoring Boolean behavior selected 1.2.3 with no changed paths instead of 1.3.0 with runtime.js.

## Execution log

- npm 11.21.3 packed both versions offline. One invocation took 0.76 s in the registry case versus 1.13 s with two.
  Synthetic archives alone would miss how npm treats bin. The expanded local comparison reused one build (0.12 s).
- TestMints and whole-change review retained the mask in one reader. A serialization assertion caught field reordering
  that would have invalidated ordinary fingerprints. Explicit ordering fixed it. IDEA formatted and inspected the guide.
