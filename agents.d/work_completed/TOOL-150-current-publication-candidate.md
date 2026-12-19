# TOOL-150 — Compare a saved publication manifest with the current build

**Work card protocol: 6**

## Goal

Let a [Fingerprint](../../tools/fingerprint-plugin/README.md) user compare against a baseline with one command. Preserve [offline comparison of two saved files](../work_completed/TOOL-147-compare-publication-fingerprints.md).

## Flow

1. Run `./gradlew -q comparePublicationFingerprints --baseline=old.tsv -Pversion=5.11.1` in a publishing build at the baseline version and target selection.
2. When the caller omits the candidate, the [plugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) supplies its generated manifest and producer. An explicit candidate from the DSL or command line replaces that default.
3. The [comparator](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) prints differences and writes the existing TSV. The caller still chooses the baseline and build inputs.

## Constraints and acceptance evidence

- In a clean packaged consumer, change a published resource and run the baseline-only command. Verify the changed file roles in both outputs. Repeat after another edit with configuration-cache reuse to expose stale candidates.
- With generation configured to fail if run, compare two saved files offline. Verify a missing explicit candidate reports unavailable without falling back to generation. Retain missing-baseline and incompatible-input diagnostics.
- Document the behavior change for an omitted candidate. Preserve the [repository's Tools-only candidate](../../build.gradle.kts) override. The root's aggregate includes other builds, so verify the actual inventory before removing any wiring. No publishing or downloads by the plugin.

## Outcome

Baseline-only comparison now builds the candidate. Explicit files remain usable offline. The root keeps its Tools-only convention.

## Execution log

- 2026-12-19 — The root build already connects a generated candidate to comparison. Standalone plugin consumers currently have to supply both files.
- 2026-12-19 — A clean consumer of the local 5.11.1 plugin JAR ran offline against a saved manifest. Editing a Java publication resource changed only `jar` and `module` in the console and TSV. Restoring it with configuration-cache reuse returned both to unchanged.
- 2026-12-19 — The root comparison against `/tmp/146release.tsv` at 5.11.1 with default targets retained all 50 publications. Sorted owner, coordinate and role fields matched across all 228 files. Only Fingerprint's binary, sources and module metadata changed. No release was published.

## Component map and test walkthrough

1. In [PublicationComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt), `baseline alone tracks a resource edit and its reversal with configuration cache reuse` saves a baseline and cleans the build. Before wiring, comparison reported a missing candidate. Exact role rows and the restored result catch stale output on either run.
2. [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) uses the task provider returned by [registerPublicationFingerprints](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) to supply the manifest convention. Gradle review confirmed that a fixed task dependency would force generation for saved files. `DSL candidate supplies the saved publication without generation` and `saved manifests explain POM and classifier differences independently of owner and row order` check both override paths with generation set to fail.
3. The existing [comparator](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) reads the selected files. `omitted baseline remains unavailable with a saved candidate` and `unusable candidates replace previous results with a reason` check the console and TSV for missing inputs and incompatible manifests. TestMints review separated the DSL success case from missing baseline validation so an early exit cannot mask a wrong candidate. The [README](../../tools/fingerprint-plugin/README.md#compare-saved-maven-publications) covers both modes and passed IDEA formatting and inspection.
