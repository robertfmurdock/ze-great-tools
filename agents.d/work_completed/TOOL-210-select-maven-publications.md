# TOOL-210 — Select Maven publications within a project

**Work card protocol: 7**

## Goal

Let a Fingerprint user inventory the Maven publications they release when one Gradle project defines additional publications. Preserve today's all-publications default within selected projects.

## Flow

In `../jsmints` at `afb9729d`, `libraries/dependency-bom/build.gradle.kts` combines a Java platform with Kotlin/JS tooling. It enables Maven publish tasks only for `bom`. The user selects this project through `publicationProjects` and needs to select just `bom` within it.

The root chooses projects with `publicationProjects`. Each publishing project can [select names locally](../../tools/fingerprint-plugin/README.md) with `fingerprintConfig.publicationNames`. Its index supplies the selected producers' rows to the manifest, which feeds comparison and optional aggregate hashing.

## Outcome

Delivered local selection with an all-publications default. This inventories intended files. Repository enablement, credentials and upload success remain outside the contract. Jsmints adoption remains a maintainer decision.

## Component map

- [FingerprintExtension](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintExtension.kt) exposes a set of Maven publication names in the publishing project.
- [selectedPublications](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) resolves names locally when the existing index provider runs. Missing names fail with the project path. Only selected publications reach `publicationFiles`, so the nested task inputs carry both the producer dependencies and cache identity. Filtering the manifest later would still run excluded producers.
- Existing `generatePublicationFingerprints` merges local and included indexes via manifests. The [reader](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) retains its ambiguity check for comparison and the [aggregate](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt).

## Test walkthrough

[PublicationFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt) exercises the consumer DSL.

- `selecting the platform removes disabled producers and keeps constraint changes in the digest` starts with all rows and an ambiguous self-comparison. Selecting only bom in the same workspace replaces the prior index, preserves the root publication and reports both coordinates unchanged. The exact descriptor task list catches late filtering. Changing just the constraint changes both manifest and digest.
- `an unknown publication fails indexing even alongside a valid name` requires the diagnostic to identify bmo and :api. A silent filter succeeded before validation.
- `early task realization respects later included build, subproject and publication selections` checks the sole alias POM row across an isolated build boundary. An ignored name selection adds a second row.

## Execution log

- Local Jsmints POMs under `libraries/dependency-bom/build/publications` show both `bom` and `kotlinMultiplatform` using `com.zegreatrob.jsmints:dependency-bom`. They came from different versions. A fresh same-run collision remains to be demonstrated. The project is outside Jsmints' current selection.

- Generated all three Jsmints POMs together at afb9729d with -Pversion=1.0.210. Both bom and kotlinMultiplatform used com.zegreatrob.jsmints:dependency-bom:1.0.210. The js artifact was dependency-bom-js. No uploads.
- The consumer reproduction scheduled both disabled POM producers and rejected the shared coordinate. Whole-change Testmints and Gradle review strengthened the unfiltered comparison check and kept selection before producer lookup. README formatting and IDEA inspection passed. No external links changed.
