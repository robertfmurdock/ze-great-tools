# TOOL-282 — Diagnose Fingerprint manifest comparisons without starting Gradle for each rule

**Work card protocol: 7**

## Goal

Fingerprint maintainers can run a single JVM example to tell why two project manifests cannot be compared or why a publication rename, row reorder or POM edit did or did not affect the result. Reduce nested Gradle builds while preserving evidence that the tasks produce and consume the right files. Keep production code, APIs and defaults unchanged.

## Flow

1. A build author runs `compareProjectFingerprints --baseline=previous.tsv`. [AggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) writes the current version and target. [compareProjects](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareProjectFingerprintsTask.kt) compares the two headers before attributing changes. The task prints the current header when they are incompatible.
2. A release owner compares saved publication inventories with `comparePublicationFingerprints` and supplies one to `aggregateFingerprints`. [compareManifests and publicationContribution](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) use Maven coordinates, roles and file evidence. Consistently renaming a Gradle owner or reordering rows leaves the findings and aggregate unchanged. Editing marker POM bytes changes the digest.

## Outcome and test walkthrough

Five nested builds replace eight. Run `./gradlew :tools:fingerprint-plugin:test --tests '*ProjectManifestTest' --tests '*PublicationManifestTest'` for the rules alone. No production changes.

1. **Project comparison.** In [ProjectFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ProjectFingerprintFunctionalTest.kt), `changing version and target regenerates the project header and reports it against the saved baseline` checks both files and the entire message. Hardcoding either field, reusing the old output or dropping the baseline option fails. Two builds change both properties together. [ProjectManifestTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/fingerprint/ProjectManifestTest.kt) isolates the rules previously exercised by separate builds. `different version requires the current project header` and `different target requires the current project header` each require the exact rejection. `matching headers and rows identify the unchanged project` rules out unconditional rejection. Producer, relocation and legacy cases still use Gradle.
2. **Saved publication comparison.** In [PublicationComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt), `saved manifests explain POM and classifier differences independently of owner and row order` covers the removed saved comparison build. Generation would fail the build. Both console and TSV must keep the renamed marker unchanged alongside exact differences. In [PublicationManifestTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationManifestTest.kt), `consistent Gradle owner rename` and `reversed coordinates and file roles` independently require the sorted unchanged summary and identical contributions. Starting with p before marker exposes input-order summaries. Ambiguous owners still fail.
3. **Aggregate handoff.** In the same functional suite, `aggregate ignores renamed and reordered publications but changes with the marker POM digest` reuses the second snapshot as the POM baseline, removing a separate setup build. Hashing raw rows breaks equality. Ignoring or failing to reread the manifest breaks inequality. The JVM `POM contents` case checks sensitivity directly. Target rejection, DSL and CLI selection, stale report replacement and generation with cache reuse remain covered.

## Execution log

- RoB asked about moving more TestKit coverage down after [TOOL-281](../work_completed/TOOL-281-fingerprint-test-feedback.md). The comparison functions already accept ordinary Kotlin values. The slower real Portal retry and KMP buildSrc edit still exercise integrations these functions cannot establish.
- Testmints review traced each removed build to the assertions above. Made renamed owners explicit and reused the same library rows across the marker edit so only its digest varies.
- Saved XML before rerunning at 25c922d5. Task-level `--rerun` on both functional classes and PublicationManifestTest, adding ProjectManifestTest after, measured 0.649s for the three replaced cases versus 0.421s for two plus 0.007s for five new JVM examples. The retained saved comparison took 0.082s then 0.086s. Summed suite durations rose from 9.209s to 9.382s. Producer and relocation alone varied from 6.543s to 6.822s including TestKit startup. They still prove actual classpath propagation and checkout independence. No whole-build speedup inferred.
