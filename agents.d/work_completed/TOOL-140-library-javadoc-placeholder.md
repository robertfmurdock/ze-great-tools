# TOOL-140 — Replace source copies in library Javadoc JARs with a README

**Work card protocol: 5**

## Goal

Reduce Maven Central upload volume by packaging one small README in each multiplatform library Javadoc JAR. Keep the actual source code in the existing sources JARs. Leave publication selection, signing, the release pause and plugin publications unchanged.

## Flow

1. Publishing a Tools library requests the [library convention's javadocJar](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) through the existing `MavenPublication.configureEach` attachment, including late JVM publications.
2. The task packages the [shared README](../../tools/gradle/javadoc/README.md) from the Tools settings directory at the archive root.
3. Readers opening the root, JVM or JS Javadoc JAR learn that generated API documentation is unavailable and can find the matching sources JAR and [project repository](https://github.com/robertfmurdock/ze-great-tools).

## Constraints and acceptance evidence

- Compare before and after in separate temporary Maven repositories at the same stable version without `-PnativeCli`. Inspect published files so a missing late-created JVM attachment would fail the check, as in [TOOL-43](../work_completed/TOOL-43-fix-gradle-plugin-publishing-metadata.md).
- For every affected coordinate, require the same classifiers and a Javadoc JAR whose only file besides the manifest is the readable root README. Verify its link and compare sources and primary artifact hashes for equality. Preserve the separate guide resources.
- Report aggregate Javadoc bytes before and after and the reduction as a share of the full unsigned payload using [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md#baseline-inventory-in-bytes). Treat local savings as an estimate. No registry writes or live quota test.

## Outcome

The 33 library Javadoc JARs fell from 368,382 to 18,348 bytes. The 350,034 bytes saved equal 17.28% of TOOL-137's 2,025,800-byte unsigned payload. The denominator is historical. This local estimate excludes changes to repository overhead and does not measure Central quota.

## Execution log

- 2026-12-19 — TOOL-137 measured 369,120 Javadoc bytes across 33 library publications. [Sonatype's requirements](https://central.sonatype.org/publish/requirements/#supply-javadoc-and-sources) allow placeholders and recommend a README directing readers to project information. This supports removing all source copies independently of selective publication.
- 2026-12-19 — Compared `a3074c3c` with this change. Gradle and whole-change review confirmed the single file input replaces the source glob while keeping lazy attachment, signing order and native guard intact. No maintained test or release wiring changes.

## Verification walkthrough

1. Following TOOL-137, a temporary Gradle init script added a file repository named Probe and disabled signing locally. Ran `publishAllPublicationsToProbeRepository` for the 11 library projects at `-Pversion=5.11.2` without native opt-in into separate empty destinations.
2. A temporary Gradle check enumerated all 11 expected triples independently of uploaded files. All 33 baseline archives failed the exact entry check. All replacements contained only the manifest and a root README matching the reviewed UTF-8 file. IDEA reported no problems or formatting changes and the repository link returned HTTP 200.
3. Every coordinate retained the same filenames and SHA-256 hashes for sources and primary JARs or KLIBs. Inspected the Digger and Tagger JVM JARs and JS KLIBs for their respective `help/*-guide.md` resources. No registry writes.
