# TOOL-243 — Carry a selective release into the next plan

**Work card protocol: 7**

## Goal

Let a composite build owner carry one portable record between Gradle runs without copying individual TSVs or supplying previous assignments by hand.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Today the [planner](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) reads a directory and an optional uniform version. Give the owner a supported way to capture an existing verified uniform inventory once.
2. Feed that record to `planSelectivePublication` with the fresh candidate. Export the resulting assignments and matching comparison inventories together for reuse after delivery verification.
3. A fresh workspace reads the record, recovers the comparison version and retains each coordinate at its assigned version. The comparison version can differ from those versions.

## Constraints and acceptance evidence

- Round-trip a two-build release with one retained and one advanced producer. Remove the original output directory. Unchanged replay selects zero additions. Inspect the next changed assignment too.
- Reject a mismatched inventory, wrong scope or unsupported format before making a usable plan. A failed rerun cannot expose yesterday’s plan as today’s success.
- Keep the existing directory interface usable. A valid record alone proves no remote delivery. [TOOL-247](TOOL-247-verified-release-baseline.md) owns that check.

## Plan

1. Extend the existing planner with a packaged export and read path for mixed versions. Bind build identities, targets, comparison inputs, assignments and candidate together.
2. Deliver the uniform entry path and document the two successive commands with the same reader. Stop at portable local reuse.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
