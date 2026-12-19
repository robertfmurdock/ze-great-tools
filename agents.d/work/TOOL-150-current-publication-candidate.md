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

## Plan

1. Wire the lazy default and cover generated, supplied and unavailable candidates in consumer tests.
2. Document both invocation modes and check the repository override against the [release rehearsal](../work_completed/TOOL-146-release-fingerprint-assets.md).

## Execution log

- 2026-12-19 — The root build already connects a generated candidate to comparison. Standalone plugin consumers currently have to supply both files.
