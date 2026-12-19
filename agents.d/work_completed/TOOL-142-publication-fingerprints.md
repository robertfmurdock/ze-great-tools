# TOOL-142 — Generate Maven publication fingerprints

**Work card protocol: 6**

## Goal

Let any Gradle build produce a portable inventory of its Maven publication files with [Fingerprint](../../tools/fingerprint-plugin/README.md). A maintainer can inspect exactly what the build produced without a baseline, publishing credentials or a destination.

## Flow

1. Today the [project report](../work_completed/TOOL-135-project-fingerprint-report.md) describes production inputs. One project can supply multiple publications, including markers with only a POM.
2. A caller runs `generatePublicationFingerprints` at the root. Participating projects supply Maven publication identities, owners and generated files, including descriptors.
3. The root merges project indexes and compatible included manifests into `build/publication-fingerprints.tsv`. The header records format, build version, target label and completeness. Rows identify publication, file role, byte size and SHA-256. A successful header-only report means empty. Collection failures fail the build.

## Constraints and acceptance evidence

- Use the packaged plugin in a standalone Maven Publish build. Match the manifest against actual generated files, including classifiers, POMs, Gradle module metadata, platforms, plugin markers and multiplatform root and target artifacts. Document exclusions such as signatures and repository indexes.
- Exercise multiple publications per project and included builds. A relocated checkout with identical outputs yields the same manifest. A missing expected file cannot silently disappear. A project without publications contributes no invented coordinates.
- Preserve aggregate and project reports. No comparison, release policy or CI integration is required to use the inventory.

## Outcome

The [public task and format](../../tools/fingerprint-plugin/README.md#inventory-maven-publication-files) ship independently of comparison and release automation. No publication credentials or repository are required.

## Execution log

- 2026-12-19 — [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md) found publications absent from project fingerprints. Split [comparison](../work_completed/TOOL-147-compare-publication-fingerprints.md) from inventory generation so the manifest can ship independently.
- 2026-12-19 — The packaged plugin in two clean standalone builds produced identical manifests. Independently matched byte counts and SHA-256 against 15 files from a platform, plugin implementation and POM-only marker, KMP root and JVM target (including sources and tooling metadata). A separate composite matched both included POMs. A non-publishing build produced only the header. A missing ZIP failed collection.
- Review found a map keyed by role could hide a missing artifact behind a second ZIP. Reproduced the false success, then replaced the map with nested publication inputs and duplicate-role validation. The generated POM advertises module metadata for component publications. Assuming every registered metadata task produces a file would break markers.
- 2026-12-19 — Reopened after reproducing a complete but empty report when tasks were realized before publications were declared. The original Java fixture also generated identical binary and sources JARs. The duplicate-role test never reached a missing file read.
- The original tests requested tasks after setup, so they missed the early snapshot taken by `tasks.all { }`. Both publication discovery and build selection now use providers. The packaged reproduction went from a header alone to five correct rows. The 15-file inventory remained byte-identical.

## Closeout review

- Trigger → build task — [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) reuses project selection and verification variants. [PublicationFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) consumes project indexes and included reports. IndexPublicationFiles wires producers, checks descriptors and streams file digests. The root checks included headers and sorts portable rows.
- Verification → consumer — [PublicationFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt) exercises the public task. “early task realization respects later included build and subproject selections” forces realization before selection and requires exactly the selected publisher under Isolated Projects. “early task realization preserves later Java and POM-only publications” forces realization before declaration and checks every row after configuration-cache reuse. A Java class makes binary and sources evidence distinct. “a missing declared artifact fails collection even when its role is unique” caught a temporary change that skipped absent files. “a duplicate role cannot hide a missing artifact behind a complete inventory” requires the specific failure and no output on a fresh build.
- Testmints, Gradle and design review traced file roles through task inputs to assertions. IDEA formatted the README and reported no problems. The inventory describes generated files only. No repository writes or release decisions were exercised.
