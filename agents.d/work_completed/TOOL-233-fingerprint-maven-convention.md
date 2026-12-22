# TOOL-233 — Incubate Maven inclusion in Fingerprint aggregates

**Work card protocol: 7**

## Goal

Let Gradle callers adopt Maven coverage or pin production-only behavior now. Deliver verified migration examples in the [Fingerprint guide](../../tools/fingerprint-plugin/README.md) and regression coverage for both choices. Keep omitted wiring production-only on this major. [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md) found the existing property sufficient.

## Flow

1. In the root build, set the aggregate’s publicationManifest from the standard generator to include Maven. To retain production-only behavior, leave explicit providers out and call publicationManifest.unsetConvention(). Keep custom producers and their dependencies intact.
2. Compare at the previous version, audit the intended publish graph independently and regenerate at the candidate version. Explain when the caller must withhold the snapshot override until a new trusted stable baseline exists.
3. Pass the verified examples and evidence to [TOOL-156](../work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion). This card closes on current-major delivery.

## Constraints and acceptance evidence

- Start with the [measured examples](../selective-publication-ideas.md#january-maven-default). Verify omitted and cleared inputs yield the same digest and skip Maven producers. Explicit inclusion must detect a selected POM change, including through an included build with no Maven at root. Check empty inventories and missing producer failure.
- Preserve custom provider precedence, dependencies, target labels and independent production and publication selection. Verify intentional exclusions and audit detection of enabled omissions. Reuse existing coverage and add focused tests for gaps.
- Check ordinary lifecycle graphs. In a disposable [Tools](../../build.gradle.kts) consumer check assemble dry run and saveCandidateFingerprints for default and nativeCli selections. Keep all three production builds and only tools Maven evidence. Verify staged TSV identity.
- Record the current-major build tested and any available shipped evidence. Keep examples runnable without a new switch or a major candidate. Coordinate with [TOOL-231](../work/TOOL-231-fingerprint-composite-guide.md) by reusing whichever example lands first.

## Outcome

[Root wiring and baseline policy](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) verified on 5.20.0. No plugin or default change. [TOOL-156](../work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion) owns the upgrade decision.

### Component map and test walkthrough

1. The root caller chooses a provider or clears the convention. [AggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) hashes the optional inventory alongside production. In [PublicationFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt), `omitting or clearing Maven skips generation while an empty inventory changes the digest` compares the two production digests and checks both tasks absent. Injecting a convention scheduled the index and failed the assertion. Explicit inclusion produces only a header here and must change the digest.
2. In the same suite, `after early inventory realization a selected included POM changes the digest but not the project report` requests only the aggregate. The root has no publisher. The selected alias row must match the included POM bytes and :lib :api must remain in the identical production report. Generating the TSV separately without wiring it left identical digests and failed the test. `publication selection after task realization is independent of tracked project inputs` varies inventory owners while retaining the same production rows and digest.
3. [PublicationAuditFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationAuditFunctionalTest.kt) exercises the independent graph. `an omitted included project is missing even with a complete marker inventory` lists all three missing roles. `selecting only bom clears the extra disabled owner at the same coordinate` verifies two publications and four files after filtering. The guide carries those checks into previous-version comparison and candidate regeneration.

## Execution log

- 2026-12-21 — Proposed from disposable builds. No implementation or default change authorized by the investigation.
- 2026-12-21 — RoB confirmed incubation now. TOOL-156 owns the possible default switch, upgrade verification and cleanup.

- 2026-12-21 — Gradle 9.9.4, GitHub release 5.20.0 central.zip JAR resolved locally (direct Maven Central URL returned 404). Java 1.2.3 matched, then differed only on the edited POM. Audit verified 1 publication / 3 files. Both candidate headers advanced to 1.2.4. Omitted and cleared matched without Maven tasks. Inclusion left ordinary assemble/check dry runs unchanged. An explicit Copy dependency survived clearing, skipped standard generation and reproduced the stale digest. Missing input failed. No upload or hosted override.
- 2026-12-21 — Disposable Tools 08294cf3, local label 9.233.0. For default and -PnativeCli=linuxX64, assemble dry runs and saveCandidateFingerprints retained command-line-tools, tools and tools-plugins production and only :tools:generatePublicationFingerprints. Both staged TSVs matched their producers byte-for-byte with the expected labels.
- 2026-12-21 — Whole diff and TestMints review strengthened the unchanged report assertion to require included production participation. Realizing the generator early preserves the inventory test while [TOOL-234](../work/TOOL-234-fingerprint-early-aggregate.md) tracks premature aggregate realization. IDEA formatting and inspection clean. No new tooling.
