# TOOL-237 — Keep published BOMs visible when production scope is restricted

**Work card protocol: 7**

## Goal

Let a Gradle maintainer restrict production fingerprinting and still cover every intended Maven publication. Deliver a verified 5.x setup in the [Fingerprint guide](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest). If current settings cannot express the required coverage, deliver the smallest compatible fix here. Recommend the omitted `publicationProjects` behavior in the [January design](../selective-publication-ideas.md#january-maven-default). RoB approved [including the selected inventory](TOOL-156-january-major-removals.md#fingerprint-maven-inclusion). Changing its membership needs a separate decision.

## Flow

1. Reproduce the [TestMints audit](../fingerprint-dogfooding.md#covering-the-release-graph) on a disposable composite with a restricted production list, an omitted platform project and a nonpublisher. Use [5.x explicit inclusion](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest). Trace the [inherited selection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) through generation, audit and comparison.
2. Compare inherited scope, independent all-project scope via `publicationProjects.set(emptySet())`, and an explicit subset. For each, save a baseline, repeat unchanged, then change only a BOM constraint at the same comparison version. Show the publish graph, TSV membership, digest, reported difference and snapshot override separately.
3. Exercise the reverse case using a project with Maven publications deliberately excluded from the release. Apply the same criteria to the [Jsmints selection](../selective-publication-ideas.md#minimum-customer-edits) including disabled variants. Show which cases need project or publication filters.
4. Apply the documented setup from a clean consumer with the packaged plugin. Audit against the intended release tasks, repair an omitted BOM using the guide and repeat the unchanged and BOM-only runs.

## Constraints and acceptance evidence

- Use local producers and [dry-run audits](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) against intended release tasks. Separate temporary publishing pauses from intended scope. No client migration, credentials or remote publication.
- Verify unchanged production selection, explicit overrides and production-only opt-out. Check a standalone inventory as well as aggregation. Count customer edits, extra producers and clean/repeat cost on a representative composite. Record baseline churn separately from changes due to a plugin upgrade.
- Show the omission in the original audit. After the fix, require the BOM POM and module in the inventory, a passing coverage audit, a stable unchanged digest and a BOM-only change visible in the comparison and aggregate. Confirm the snapshot override cannot hide that change. Verify deliberately excluded publications stay out under the documented restricted setup.
- Compare ongoing cost and omission risk separately from upgrade churn. Give each caller a working configuration and explain what would change the recommendation. Preserve 5.x defaults. Record the proposed major behavior and migration checks in [TOOL-156](TOOL-156-january-major-removals.md#fingerprint-maven-inclusion).

## Plan

1. Reproduce the omission and deliberate exclusion. Measure the three choices and resolve any selection gaps in the same consumer.
2. Deliver the verified configuration and any necessary compatible fix. Replay the guide against both release scopes and carry the evidence into the January decision.

## Execution log

- 2026-12-21 — The 5.20.0 audit found two missing BOM files. Selecting all publication projects recovered both. Digest and upgrade impact need separate evidence.
- 2026-12-22 — The audit workaround needs verification through the aggregate and snapshot decision. A recommendation alone leaves callers to reconstruct that wiring.
