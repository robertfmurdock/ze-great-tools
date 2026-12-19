# TOOL-140 — Replace source copies in library Javadoc JARs with a README

**Work card protocol: 5**

## Goal

Reduce Maven Central upload volume by packaging one small README in each multiplatform library Javadoc JAR. Keep the actual source code in the existing sources JARs. Leave publication selection, signing, the release pause and plugin publications unchanged.

## Flow

1. Today the [library convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) copies every Kotlin and Markdown file under `src` into `javadocJar`, including tests and unrelated platforms.
2. Have the same task package a shared `README.md` at the archive root. Explain that generated API documentation is unavailable and direct readers to the [project repository](https://github.com/robertfmurdock/ze-great-tools) and the corresponding sources JAR.
3. Keep attaching the task to every Maven publication with `configureEach`. A consumer opening the root, JVM or JS Javadoc JAR finds the README. Source browsing continues to use the sources JAR.

## Constraints and acceptance evidence

- Compare before and after in separate temporary Maven repositories at the same stable version without `-PnativeCli`. Inspect published files so a missing late-created JVM attachment would fail the check, as in [TOOL-43](../work_completed/TOOL-43-fix-gradle-plugin-publishing-metadata.md).
- For every affected coordinate, require the same classifiers and a Javadoc JAR whose only file besides the manifest is the readable root README. Verify its link and compare sources and primary artifact hashes for equality. Preserve the separate guide resources.
- Report aggregate Javadoc bytes before and after and the reduction as a share of the full unsigned payload using [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md#baseline-inventory-in-bytes). Treat local savings as an estimate. No registry writes or live quota test.

## Plan

1. Capture the local baseline, replace the convention's source glob with the shared README, verify the published archives and record the savings. Run the repository check.

## Execution log

- 2026-12-19 — TOOL-137 measured 369,120 Javadoc bytes across 33 library publications. [Sonatype's requirements](https://central.sonatype.org/publish/requirements/#supply-javadoc-and-sources) allow placeholders and recommend a README directing readers to project information. This supports removing all source copies independently of selective publication.
