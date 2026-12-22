# TOOL-260 — Keep the verified aggregate through selective delivery

**Work card protocol: 7**

## Goal

Give the TestMints release owner a repeatable comparison after mixed delivery. Proposed owner is the TestMints release build maintainer.

## Flow

Capture the uniform candidate digest and log during verification. Carry that immutable pair through plan and release to the matching draft with the selective record and proof. Compare at the published tag from a fresh checkout.

## Constraints and acceptance evidence

Reproduce the 1.2.4 same-path mismatch and the moved-path control below. Verify both attached files after mixed release, reject missing or stale inputs, preserve snapshot and pause behavior. Require equality at the same path, visible real differences at B and a five-advance processor plan at A. Run the mixed consumer and force unchanged replay with zero uploads.

## Plan

Use the existing verification graph and declared Gradle outputs for capture. Bind draft inputs to the verified candidate and demonstrate that regenerating mixed outputs cannot replace them. Use local destinations only.

## Execution log

- 2026-12-22 — Proposed from the [two-path TestMints rehearsal](../selective-publication-ideas.md#fresh-runners-and-checkout-paths). RoB owns adoption.
