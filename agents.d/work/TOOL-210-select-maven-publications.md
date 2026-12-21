# TOOL-210 — Select Maven publications within a project

**Work card protocol: 7**

## Goal

Let a Fingerprint user inventory the Maven publications they release when one Gradle project defines additional publications. Preserve today's all-publications default within selected projects.

## Flow

In `../jsmints` at `afb9729d`, `libraries/dependency-bom/build.gradle.kts` combines a Java platform with Kotlin/JS tooling. It enables Maven publish tasks only for `bom`. The user selects this project through `publicationProjects` and needs to select just `bom` within it.

Today [publicationInputs](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) enumerates every Maven publication. Apply the selection before resolving producers for `indexPublicationFiles`. Carry the resulting rows through `generatePublicationFingerprints` to both aggregate hashing and `comparePublicationFingerprints`. Keep the [reader's](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) rejection of ambiguous coordinates.

## Constraints and acceptance evidence

- Exercise a selected project with a platform and a disabled publication sharing its coordinates, plus a disabled JS coordinate. With only the platform selected, verify only its producers run for inventory, the other project's publications survive, and self-comparison succeeds. A platform constraint edit must change the report and opted-in digest.
- Verify a misspelled publication fails with project and name. Unconfigured consumers retain existing rows and ambiguity checks. Exercise included builds and Isolated Projects without reading another project's publication model.
- Selection describes intended files. Repository-specific enablement, credentials and successful upload cannot be inferred from publication registration.

## Plan

1. Reproduce the collision in a consumer build. Confirm the publication names and same-version coordinates with the Jsmints build shape.
2. Deliver project-local selection, validation, consumer coverage and a [README](../../tools/fingerprint-plugin/README.md) example together. Check that changing selection invalidates cached results.

## Execution log

- Local Jsmints POMs under `libraries/dependency-bom/build/publications` show both `bom` and `kotlinMultiplatform` using `com.zegreatrob.jsmints:dependency-bom`. They came from different versions. A fresh same-run collision remains to be demonstrated. The project is outside Jsmints' current selection.
