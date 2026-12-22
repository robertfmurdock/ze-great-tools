# TOOL-228 — Use Fingerprint’s compareRelease in Tools CI

**Work card protocol: 7**

## Goal

Make the safest complete Fingerprint integration the easiest to adopt. Replace the manual fingerprint downloads and comparisons in the [Tools workflow](../../.github/workflows/main.yml) with the public [compareRelease task](../../tools/fingerprint-plugin/README.md#compare-a-release). Give other maintainers a working example that preserves Tools’ release gates.

## Flow

1. On a build, resolve the previous version once. Preserve the distinction between confirmed first release and uncertain history. Only for a trusted numeric tag, pass the version and a fresh empty absolute staging directory to comparison and retain both for planning.
2. Run `./gradlew -q --continue -Pversion="$PREVIOUS_VERSION" :compareRelease --github --directory="$PREVIOUS_ASSETS" --reports=all --export-match` with release targets. Start each decision at false. Keep comparison optional. In the separate required `calculateVersion` step, force a snapshot only on a successful comparison step with its own true export.
3. On stable builds, reuse the staged evidence for [planned publication](../context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication). Preserve the separate versions retry, release listing, candidate save at the calculated version, preview and delivery checks. Snapshots still skip stable preparation.

## Constraints and acceptance evidence

- Compare the current workflow with the delivered diff. Record customer-maintained lines, repeated choices, Actions steps and Gradle launches on match and non-match in the [release cycle review](../selective-publication-ideas.md#release-cycle-review). Explain differences in retries, report presentation and remaining shell code. Keep release policy and plugin API unchanged.
- Exercise the actual decision inputs with local staged files or a disposable download stand-in. Show match without report downloads, POM-only difference with diagnostics, missing digest, failed producer, and failure after export. Only the successful match passes true. Check skipped comparison for first release and uncertain history separately. Required calculation failure must stop delivery.
- Verify the workflow parses after removing shared YAML anchors. The versions download currently reuses the Maven retry block. Show that a listed but incomplete Maven transfer still blocks stable planning and uncertain history cannot become confirmed absence. Reuse existing checks and the [comparison rehearsal](../selective-publication-ideas.md#single-task-rehearsal) where representative. Document local versus hosted limits. No publishing or release dispatch.

## Outcome

[Tools CI](../../.github/workflows/main.yml#L57-L115) now uses the public task. The [cycle review](../selective-publication-ideas.md#tools-adoption-at-tool-228) records the measured reduction and tradeoffs.

## Component map and test walkthrough

1. **Resolve previous release.** The workflow retains Tagger lookup and fresh directory allocation. Replayed the parsed Bash with disposable Gradle and Git answers. A numeric triple exported both inputs. Null with no tags exported only first-release. Null with tags, failed listing and malformed version failed without exports. Both absent and uncertain history skip comparison.
2. **Compare and calculate.** [Root wiring](../../build.gradle.kts#L328-L336) retains default targets and Tools Maven inputs. The old aggregate success hook is gone. [ReleaseComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt) checks the request sequence and export across equality and interruption in `repeatedComparisonDiscardsInterruptedMatchingDownloadsAndKeepsIndependentReports`. In `failedProducerLeavesMatchingStaleDigestUnavailable` equal stale bytes cannot mask failed production. Reports stage but the flag stays false. The required Version step consumes the comparison outcome and flag together.
3. **Stable preparation and delivery.** Snapshot conditions still bypass versions, listing and preparation. Stable retains the separate versions loop (partial first attempt, complete second promoted in local replay), listing, candidate save, preview and generated versions. [PublicationPreviewTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) checks no plan on missing listing in `failedReleaseLookupCannotAuthorizeFullRecovery` and stale plan removal on short versions data in `interruptedTransferInvalidatesPreviousPlanUntilSuccessfulRetry`. Build and delivery remain downstream of required calculation and preparation.

## Execution log

- 2026-12-21 — Requested as the first application of the [worked guide](../../tools/fingerprint-plugin/README.md#work-through-a-java-release). The scope and handoff investigations can proceed independently.

- 2026-12-21 — Before migration, replaying failed comparison with true still passed true. Parsed the final YAML with Ruby Psych including aliases and evaluated its guard locally for success, failure and skipped crossed with both flags. Only success with true passed true. A stub calculation exiting 42 stopped the local sequence. A permanent Actions emulator would duplicate runner semantics for one expression. Used disposable probes alongside existing Gradle coverage.
- Tools 9.9.6 with default targets and stand-in gh requested only the digest on match and exported true. Missing digest retried, staged log and projects, discarded both partial Maven downloads and left false. A saved four-file baseline and temporary Tools BOM description edit showed only changed POM and no export. With the missing Maven file listed, `previewPublication --candidate=9.9.7 --require-listing` rejected incomplete transfer. At 0.0.0 without previous inputs it rejected uncertain history and produced a full plan only with first-release. Preview ran without preparation. No hosted runner, real downloads, dispatch or publishing.
- Whole diff, Gradle wiring and Testmints assertion review found no further changes. Keeping only the flag would miss late failure. The removed report steps and hook have no remaining CI consumers.
