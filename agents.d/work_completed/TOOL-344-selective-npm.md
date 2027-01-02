# TOOL-344 — Publish a changed npm package and resume safely

**Work card protocol: 8**

## Goal

Let a Gradle caller publish only a changed package at the shared release version and recover an interrupted upload [#431](https://github.com/robertfmurdock/ze-great-tools/issues/431). Preserve the [local comparator](TOOL-301-compare-npm-packages.md) on 6.x. Coordinate future changes with [TOOL-345](../work/TOOL-345-release-upgrades.md).

## Flow

The caller builds and checks a tarball. Its local manifest participates in release selection without network access. For authorized delivery, resolve latest once per attempt, compare that exact version and retain it on equality. For a change, bind the verified bytes to the intended package and version. Check exact target integrity before upload or recovery and report the actual delivered version.

## Constraints and acceptance evidence

- Exercise Kotlin/JS and npm-produced packages. A version-only bump retains the previous version. A README or executable-bit change can trigger a JS-only release. Preserve explicit metadata policies. Comparison cannot publish.
- Require explicit first publication. Reject malformed archives, wrong identity, changed bytes after verification, integrity conflicts and uncertain registry responses. Simulate acceptance followed by lost acknowledgement. Retry must recognize the exact accepted bytes without resubmission, even if latest moved.

### Tools dogfooding

Use the public delivery path for Tools’ CLI tarballs. Trace [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) through [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and replace duplicated missingNpm and npmPublished decisions where applicable. Show the caller diff and how Tools keeps npm aligned with the approved JVM and native origins. Exercise retention, a selected upload and a lost acknowledgement through Tools against a controlled registry. Verify the recorded version and submission count. If latest disagrees with the approved origin, prevent silent substitution. Avoid a second independent release decision.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Outcome

The [npm guide](../../tools/npm-package-plugin/README.md#deliver-a-checked-package) covers checked delivery and recovery. Tools retains cross-platform selection and supplies exact targets to the same verifier. A new draft promotion or named clearance authorizes submission. Retrying without either verifies only.

**Component map and test walkthrough** — [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) exercises the Tools handoff. `githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered` checks the retained version before saving a CLI plan. `retryUsesOnlyVerifiedSelectedTarballsEvenIfAStalePackageRemains` checks selected filenames, package identities, hashes and promotion identity. In [NpmRegistryTest](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmRegistryTest.kt), `retryFindsTheApprovedDiggerBytesAfterLostAcknowledgementEvenWhenLatestMoved` checks the exact submitted bytes, one submission and the recovered 1.3.0 after latest moves to 1.4.0. `conflictingOrUncertainSecondTargetStopsTheEntireBatch` covers preflight. The integrated check passed with 23 npm tests, 16 distribution tests and 23 Tagger task cases. The two sides run separately for the JVM compatibility reason below.

## Execution log

- 2027-01-01 — [TOOL-301](TOOL-301-compare-npm-packages.md) covers local comparison. A GitHub release cannot prove npm delivery.

- Read-only comparison — Coupling resolves latest, packs the exact baseline and compares before its optional publish. TestMints JS fetches the package listing, packs the selected version, ignores devDependencies and passes a boolean to delivery. [comparePublishedNpmPackage](../../tools/npm-package-plugin/README.md#compare-with-the-npm-registry) reuses the local candidate and exclusions, checks both package identities and compares against a verified exact tarball. [NpmRegistryTest](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmRegistryTest.kt) observes the scoped GETs, retained version and stale-report removal. Removing integrity enforcement let a substituted tarball suppress release. Ignoring the executable change selected 1.2.3 instead of 1.10.0. Both faults were restored and the suite passed.
- Tools already selects CLI origins in CliPlan across npm, JVM and native. A second comparison against latest could contradict that approval. The delivery slice must use the approved archive's digest and exact target, preserve preflight across all selected packages and check retained origins without uploading them. This comparison slice makes no registry writes and verifies no live delivery.

- Delivery — [deliverNpmPackage](../../tools/npm-package-plugin/README.md#deliver-a-checked-package) requires a SHA-256 from the consumer check and snapshots the approved tarball. Verification is the default. Fresh changes, first publication and exact approved batches use the same integrity checks. All targets are checked before submission. The caller still builds and tests packages, authorizes delivery and provides trusted publishing CI.
- Tools — [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) requires the exact retained npm versions before saving the cross-platform plan. [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) now supplies staged identities and approved GitHub digests. The [root](../../build.gradle.kts) uses the public batch operations for retention, submission and recovery, replacing missingNpm, npmPublished and direct process management. The existing JVM/native origin remains authoritative.
- RoB approved explicit [clearance per missing target](../context/GITHUB_ACTIONS_PLAYBOOK.md#retry-one-channel) for recovery. A second 404 after a lost reply cannot prove an upload never happened. Ignoring the acceptance result made the recovery test report success instead of stopping. Independent review found that an already published release can succeed on a repeated combined run. [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubAssetsTask.kt) exposes an execution-only promotion ID after a successful draft edit and verification. Replays and lost edit replies retain their prior success semantics without authorizing another upload. Tools checks the staged release ID.
- The reviewer identified that TestMints JS and TestMints pack an explicit public access declaration. Accept exactly that publishConfig and reject overrides. Controlled registry examples use their package name and metadata policy and the Digger CLI package name, package-name extension, JS entry point and executable layout. Local Digger output inspected was a development build at 0.0.0-unspecified. A direct test dependency on Tools conventions failed because Gradle emitted JVM 22 classes and the plugin suite uses JVM 21. Keep tests on each side of the staged package handoff. Registry, npm process and GitHub tests use local fixtures. No external writes or real provenance verification.
- **Independent review** — The layout agent reviewed the patch in about 2½ minutes and rechecked the promotion proof and public-access corrections. Token usage unavailable. The lead checked registry requests, authorization, the CLI version handoff and regression assertions. Keep workflow serialization since two jobs could otherwise both observe the same draft.
