# TOOL-231 — Show how to verify a composite Fingerprint setup

**Work card protocol: 7**

## Goal

Help a release maintainer verify both the digest input and the intended Maven graph with the existing public API. [TOOL-229 evidence](../selective-publication-ideas.md#declarative-adoption) shows each check can pass while the other misses a publication change.

## Flow

Extend the [Java release](../../tools/fingerprint-plugin/README.md#work-through-a-java-release) with an included Java build. Follow the root provider through previous-version comparison, check the inventory independently against the included publish entry point and regenerate at the candidate version. Keep handoff in [TOOL-230](../work/TOOL-230-fingerprint-safe-handoff.md).

## Constraints and acceptance evidence

- Show the current provider as a way to try Maven inclusion before the January 2027 major. Check [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md) and the [release register](../work/TOOL-156-january-major-removals.md) when writing. Label examples by supported version and use only available settings. Reuse the [migration examples](../work_completed/TOOL-233-fingerprint-maven-convention.md) if available. The composite walkthrough can ship independently. TOOL-156 owns the final upgrade diff.
- Show permanent edits separately from local resolution. Explain when production selection suffices, how to override it, where to filter names and how target labels relate to actual targets.
- Replay the documented steps in a disposable build. Unchanged inputs match. A selected POM edit changes the digest despite unchanged project diagnostics. Omitting an enabled publication from both inventories still matches but fails the dry-run audit. Restore coverage, verify counts and check both candidate headers.
- Explain when to re-audit or replace a baseline and why custom producers need an inventory identity check. Preserve aggregate-only behavior. No publication, client edits or API changes.

## Outcome

[Verify a composite Java release](../../tools/fingerprint-plugin/README.md#verify-a-composite-java-release) extends the single-build guide with a nonpublishing root and an included publisher. Existing 5.x API and production-only behavior unchanged.

### Component map and replay

1. The root provider connects the [standard generator](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) to the [aggregate](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt). [Comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) matched at 1.2.3, then identified only the selected main POM edit. Project TSV identical, including :lib.
2. [Audit preparation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) used the root inventory against :lib:publish. Verified 1 publication / 3 files. Filtering out extra on both sides hid its POM edit from comparison. The dry run failed naming example:lib-extra. Removing the filter verified 2 publications / 4 files.
3. The existing save_candidate helper regenerated both TSV headers at 1.2.4 / default with complete publication status.

## Execution log

- 2026-12-21 — Proposed after [TOOL-229](../work_completed/TOOL-229-fingerprint-declarative-adoption.md). Documentation approval remains open.
- 2026-12-21 — RoB confirmed current-major incubation. Proceed with the existing provider.
- 2026-12-21 — Replayed with the local 5.20.0 release JAR and Gradle 9.9.4. No publishing or client changes. Whole-change review reused the existing save helper and migration guidance and clarified failure handling. IDEA formatting, inspection and checkMarkdownLinks passed. The saved 1.2.4 candidate matched on replay.
