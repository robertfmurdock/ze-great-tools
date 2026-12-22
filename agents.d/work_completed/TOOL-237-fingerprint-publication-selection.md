# TOOL-237 — Keep published BOMs visible when production scope is restricted

**Work card protocol: 7**

## Goal

Let a Gradle maintainer restrict production fingerprinting and still cover every intended Maven publication. Deliver a verified 5.x setup in the [Fingerprint guide](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest). If current settings cannot express the required coverage, deliver the smallest compatible fix here. Recommend the omitted `publicationProjects` behavior in the [January design](../selective-publication-ideas.md#january-maven-default). RoB approved [including the selected inventory](../work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion). Changing its membership needs a separate decision.

## Flow

1. Reproduce the [TestMints audit](../fingerprint-dogfooding.md#covering-the-release-graph) on a disposable composite with a restricted production list, an omitted platform project and a nonpublisher. Use [5.x explicit inclusion](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest). Trace the [inherited selection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) through generation, audit and comparison.
2. Compare inherited scope, independent all-project scope via `publicationProjects.set(emptySet())`, and an explicit subset. For each, save a baseline, repeat unchanged, then change only a BOM constraint at the same comparison version. Show the publish graph, TSV membership, digest, reported difference and snapshot override separately.
3. Exercise the reverse case using a project with Maven publications deliberately excluded from the release. Apply the same criteria to the [Jsmints selection](../selective-publication-ideas.md#minimum-customer-edits) including disabled variants. Show which cases need project or publication filters.
4. Apply the documented setup from a clean consumer with the packaged plugin. Audit against the intended release tasks, repair an omitted BOM using the guide and repeat the unchanged and BOM-only runs.

## Constraints and acceptance evidence

- Use local producers and [dry-run audits](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) against intended release tasks. Separate temporary publishing pauses from intended scope. No client migration, credentials or remote publication.
- Verify unchanged production selection, explicit overrides and production-only opt-out. Check a standalone inventory as well as aggregation. Count customer edits, extra producers and clean/repeat cost on a representative composite. Record baseline churn separately from changes due to a plugin upgrade.
- Show the omission in the original audit. After the fix, require the BOM POM and module in the inventory, a passing coverage audit, a stable unchanged digest and a BOM-only change visible in the comparison and aggregate. Confirm the snapshot override cannot hide that change. Verify deliberately excluded publications stay out under the documented restricted setup.
- Compare ongoing cost and omission risk separately from upgrade churn. Give each caller a working configuration and explain what would change the recommendation. Preserve 5.x defaults. Record the proposed major behavior and migration checks in [TOOL-156](../work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion).

## Outcome

The [5.20.0 guide](../../tools/fingerprint-plugin/README.md#cover-a-bom-outside-the-production-list) covers both release scopes without changing production or plugin defaults. [Results and advice](../selective-publication-ideas.md#publication-project-selection) support independent all-project selection. [TOOL-156](../work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion) owns the separate decision and candidate checks.

## Execution log

- 2026-12-21 — The 5.20.0 audit found two missing BOM files. Selecting all publication projects recovered both. Digest and upgrade impact need separate evidence.
- 2026-12-22 — The audit workaround needs verification through the aggregate and snapshot decision. A recommendation alone leaves callers to reconstruct that wiring.
- 2026-12-22 — Replayed the packaged plugin against a clean composite and a disposable Jsmints archive. Existing settings sufficed. The unfiltered Jsmints inventory failed aggregation on the shared coordinate. No release or customer checkout changed.

## Component map and evidence walkthrough

1. **Release intent.** The [original audit](../fingerprint-dogfooding.md#covering-the-release-graph) counted 472 TestMints files before and 474 after repair. Reproduced the two missing roles with a Java resource JAR, a java-platform constraint on example:api (1.0 → 1.1) and a nonpublisher. The guide's trial dry run always scheduled API and platform. An optional internal Java publisher stayed outside those tasks.
2. **Selection.** [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) supplies the inherited convention. [Generation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) resolves selected local paths and merges included manifests. Standalone `:generatePublicationFingerprints` and aggregate inventories agreed byte for byte per scope. Pinning inheritance reproduced the omission. The explicit subset excluded all three internal files. The Jsmints replay used the [customer edits](../selective-publication-ideas.md#minimum-customer-edits) with the local release JAR and independently audited the intended tasks.
3. **Decision.** [Aggregation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) consumed the standard provider. Clearing it skipped Maven work and held 3d52e31f across the edit. [Comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) used each saved directory with all reports and a fresh export path. The [measurements](../selective-publication-ideas.md#publication-project-selection) distinguish a false match from a verified one. Replaying the guide's literal all and restricted assignments produced the same verified five files and withheld export on the edit. The guide guard therefore leaves force-snapshot false. No hosted job or Tagger calculation ran.
4. **Review.** Checked the whole documentation diff against the generator, independent audit, aggregate and export paths. Widening production would change project diagnostics. Retained the provider wiring and existing filters. No maintained build logic or test changes. IDEA formatting and inspections passed on the guide. Relative links checked with `checkMarkdownLinks`.
