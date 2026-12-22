# TOOL-237 — Should Maven coverage follow production project selection?

**Work card protocol: 7**

## Goal

Help a maintainer who selects production projects avoid silently missing a published BOM. Recommend how Fingerprint should select Maven projects when the caller omits `publicationProjects`. Add a worked decision to the [January design](../selective-publication-ideas.md#january-maven-default). RoB approved [including the selected inventory](TOOL-156-january-major-removals.md#fingerprint-maven-inclusion). The contents of that selection remain a separate decision.

## Flow

1. Reproduce the [TestMints audit](../fingerprint-dogfooding.md#covering-the-release-graph) on a disposable composite with a restricted production list, an omitted platform project and a nonpublisher. Use [5.x explicit inclusion](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest). Trace the [inherited selection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) through generation, audit and comparison.
2. Compare inherited scope, independent all-project scope via `publicationProjects.set(emptySet())`, and an explicit subset. For each, save a baseline, repeat unchanged, then change only a BOM constraint at the same comparison version. Show the publish graph, TSV membership, digest, reported difference and snapshot override separately.
3. Exercise the reverse case using a project with Maven publications deliberately excluded from the release. Apply the same criteria to the [Jsmints selection](../selective-publication-ideas.md#minimum-customer-edits) including disabled variants. Show which cases need project or publication filters.

## Constraints and acceptance evidence

- Use local producers and [dry-run audits](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) against intended release tasks. Separate temporary publishing pauses from intended scope. No client migration, credentials or remote publication.
- Verify unchanged production selection, explicit overrides and production-only opt-out. Check a standalone inventory as well as aggregation. Count customer edits, extra producers and clean/repeat cost on a representative composite. Record baseline churn separately from changes due to a plugin upgrade.
- Decide whether broader coverage prevents observed omissions at acceptable cost, or inherited scope with explicit configuration or a targeted diagnostic is preferable. Show the smallest working 5.x configuration and the proposed upgrade for each affected caller. Identify what could reverse the recommendation. Stop if existing behavior and guidance suffice. No default change on this card.

## Plan

1. Run the BOM control and counterexample, measure the viable choices, then publish the recommendation and migration examples together.

## Execution log

- 2026-12-21 — The 5.20.0 audit found two missing BOM files. Selecting all publication projects recovered both. Digest and upgrade impact need separate evidence.

## Cards to write

- If a change earns its cost, write the smallest compatible Fingerprint implementation or guide card with the observed failing consumer, accepted alternatives and regression checks. Link any proposed major switch both ways with TOOL-156 and leave approval to RoB. If only transition verification remains, give that evidence to TOOL-156 directly.
