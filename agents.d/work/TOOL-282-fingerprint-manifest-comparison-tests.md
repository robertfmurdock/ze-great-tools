# TOOL-282 — Diagnose Fingerprint manifest comparisons without starting Gradle for each rule

**Work card protocol: 7**

## Goal

Fingerprint maintainers can run a single JVM example to tell why two project manifests cannot be compared or why a publication rename, row reorder or POM edit did or did not affect the result. Reduce nested Gradle builds while preserving evidence that the tasks produce and consume the right files. Keep production code, APIs and defaults unchanged.

## Flow

1. A build author runs `compareProjectFingerprints --baseline=previous.tsv`. [AggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) writes the current version and target. [compareProjects](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareProjectFingerprintsTask.kt) compares the two headers before attributing changes. The task prints the current header when they are incompatible.
2. A release owner compares saved publication inventories with `comparePublicationFingerprints` and supplies one to `aggregateFingerprints`. [compareManifests and publicationContribution](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) use Maven coordinates, roles and file evidence. Consistently renaming a Gradle owner or reordering rows leaves the findings and aggregate unchanged. Editing marker POM bytes changes the digest.

## Constraints and acceptance evidence

- Use existing internal functions and real manifest rows. Follow [Testmints review](../context/TESTING.md#test-review). For each removed build, identify the regression it caught and the remaining assertion that would fail. A direct comparison cannot show that Gradle forwarded an option, invalidated a task, skipped generation or replaced a report.
- Starting point at `55e8b0d1` from local functional XML and counting TestKit calls including setup. The three examples below cost eight nested builds and 0.546s combined. Aim for five builds if the same integration evidence survives. The main gain is diagnostic clarity. Save XML before rerunning, compare equivalent task-level `--rerun` filters including new tests and affected callers, and separate startup from work removed. Run focused `:tools:fingerprint-plugin:test` and `:tools:fingerprint-plugin:functionalTest` filters, then `./gradlew check -q --console=plain`.

## Plan

1. **Project compatibility.** [Different project versions or target selections](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ProjectFingerprintFunctionalTest.kt) uses three builds (0.195s) and checks the same prefix twice. Give `compareProjects` valid matching project rows and vary only version or only target in independently named cases. Require the exact diagnostic including the current header. A compatible control must identify the unchanged project. Try two TestKit runs in one checkout with a saved baseline and changed properties. Check both generated headers exactly, including a non-default target and distinct versions, and the task's diagnostic. Hardcoding either field or reusing stale output must fail. Keep real producer, relocation and legacy comparison cases.
2. **Publication identity.** [Aggregate and saved comparison ignore consistent owner changes and row order](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt) uses three builds (0.192s). `changed marker POM changes the aggregate digest` uses two (0.159s). Extend [PublicationManifestTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationManifestTest.kt) with separate owner-only and order-only edits across multiple coordinates and roles. Require exact ordered unchanged summaries and identical contributions. Reuse existing POM sensitivity and ambiguous-owner checks. Keep the saved-file TestKit case that checks exact console and TSV differences, including unchanged renamed evidence and no generation.
3. **Aggregate handoff.** Try one isolated TestKit sequence with an original inventory, an equivalent renamed and reordered inventory, then that same inventory with only the marker digest changed. Snapshot each aggregate before the next write. Equality followed by inequality catches hashing raw rows and ignoring the manifest entirely. Preserve target mismatch, DSL and CLI selection, stale report replacement and real generation with cache reuse. Keep separate builds if a cheaper path loses a distinct observation.

## Execution log

- RoB asked about moving more TestKit coverage down after [TOOL-281](../work_completed/TOOL-281-fingerprint-test-feedback.md). The comparison functions already accept ordinary Kotlin values. The slower real Portal retry and KMP buildSrc edit still exercise integrations these functions cannot establish.
