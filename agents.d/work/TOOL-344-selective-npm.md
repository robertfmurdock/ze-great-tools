# TOOL-344 — Publish a changed npm package and resume safely

**Work card protocol: 8**

## Goal

Let a Gradle caller publish only a changed package at the shared release version and recover an interrupted upload [#431](https://github.com/robertfmurdock/ze-great-tools/issues/431). Preserve the [local comparator](../work_completed/TOOL-301-compare-npm-packages.md) on 6.x. Coordinate future changes with [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

The caller builds and checks a tarball. Its local manifest participates in release selection without network access. For authorized delivery, resolve latest once per attempt, compare that exact version and retain it on equality. For a change, bind the verified bytes to the intended package and version. Check exact target integrity before upload or recovery and report the actual delivered version.

## Constraints and acceptance evidence

- Exercise Kotlin/JS and npm-produced packages. A version-only bump retains the previous version. A README or executable-bit change can trigger a JS-only release. Preserve explicit metadata policies. Comparison cannot publish.
- Require explicit first publication. Reject malformed archives, wrong identity, changed bytes after verification, integrity conflicts and uncertain registry responses. Simulate acceptance followed by lost acknowledgement. Retry must recognize the exact accepted bytes without resubmission, even if latest moved.

### Tools dogfooding

Use the public delivery path for Tools’ CLI tarballs. Trace [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) through [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and replace duplicated missingNpm and npmPublished decisions where applicable. Show the caller diff and how Tools keeps npm aligned with the approved JVM and native origins. Exercise retention, a selected upload and a lost acknowledgement through Tools against a controlled registry. Verify the recorded version and submission count. If latest disagrees with the approved origin, prevent silent substitution. Avoid a second independent release decision.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Bind approval to the checked tarball and prove exact-version recovery after a lost acknowledgement against a controlled registry. Keep construction and consumer checks with the project.
2. Use the approved CLI origin in Tools and preflight the whole selection before publishing any package.
3. Obtain independent review of the retry path and the boundary between local comparison and publication.

## Execution log

- 2027-01-01 — [TOOL-301](../work_completed/TOOL-301-compare-npm-packages.md) covers local comparison. A GitHub release cannot prove npm delivery.

- Read-only comparison — Coupling resolves latest, packs the exact baseline and compares before its optional publish. TestMints JS fetches the package listing, packs the selected version, ignores devDependencies and passes a boolean to delivery. [comparePublishedNpmPackage](../../tools/npm-package-plugin/README.md#compare-with-the-npm-registry) reuses the local candidate and exclusions, checks both package identities and compares against a verified exact tarball. [NpmRegistryTest](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmRegistryTest.kt) observes the scoped GETs, retained version and stale-report removal. Removing integrity enforcement let a substituted tarball suppress release. Ignoring the executable change selected 1.2.3 instead of 1.10.0. Both faults were restored and the suite passed.
- Tools already selects CLI origins in CliPlan across npm, JVM and native. A second comparison against latest could contradict that approval. The delivery slice must use the approved archive's digest and exact target, preserve preflight across all selected packages and check retained origins without uploading them. This comparison slice makes no registry writes and verifies no live delivery.
