# TOOL-212 — Verify the published WDIO executable across clean builds

**Work card protocol: 7**

## Goal

Give maintainers a repeatable result in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md) showing whether the Maven inventory detects a changed Jsmints runner and stays stable when only the checkout location changes. This informs whether to include the linked executable in release comparisons and where any fix belongs.

## Flow

In `../jsmints/libraries/wdiorunner/build.gradle.kts` at `afb9729d`, the production Kotlin/JS linker feeds both an outgoing `executable` configuration and a separate `jar:executable` per Maven publication. The published `wdiotest.gradle.kts` requests the runner from Maven. [Project discovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) looks for API/runtime elements. [Maven discovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) follows attached artifacts. Run `generatePublicationFingerprints` for the runner, compare saved reports and check the opted-in aggregate decision.

## Constraints and acceptance evidence

- In two clean, differently located copies use the same current plugin, version, toolchain and targets with build cache disabled. Select the runner for Maven evidence in isolation. Record the task graph and confirm each expected classifier against its actual publication JAR, size and digest. Inspect the runner JS entry the consumer extracts.
- Compare untouched copies first. Trace unexpected differences into archive members, generated JS, source maps or metadata before assigning cause. Preserve exact byte comparisons. [Prior KLIB relocation findings](../work_completed/TOOL-172-reproducible-cli-klibs.md) motivate a probe only.
- In a scratch copy change only the executable JAR content, keeping the KLIB fixed. Identify changed roles per coordinate, including any derived metadata. Compare with and without inventory in the digest. A project-only match cannot establish executable equality.

## Plan

1. Capture a clean same-version inventory pair and identify the files actually hashed for each publication.
2. Run the classifier edit and document the comparison, limits and reproduction. Open a focused follow-up for any unexplained omission or unstable producer.

## Execution log

- The existing Jsmints aggregate log lists `wdiorunner-js.klib` and the metadata JAR, with no executable row. No fresh publication comparison has established a failure.
