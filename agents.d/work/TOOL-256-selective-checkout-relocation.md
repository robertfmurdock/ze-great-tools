# TOOL-256 — Can a fresh runner reuse a selective release from another checkout path?

**Work card protocol: 7**

## Goal

Decide what checkout layout a release owner needs for reliable selective publication. [TOOL-254](../work_completed/TOOL-254-testmints-selective-release-rehearsal.md) held the absolute path fixed. Can identical sources move between ordinary runners without needless releases, while real edits still advance every affected publication? RoB owns any portability requirement and compiler or workflow changes.

## Flow

1. Capture a verified TestMints baseline at path A using the [grouped rehearsal](../selective-publication-ideas.md#one-time-changes). Preserve only the external repositories, trusted release assets and declared CI inputs.
2. From clean exports at A and B run the aggregate comparison and [selective plan](../selective-publication-ideas.md#stable-release-loop) against that same baseline. Record what normal CI would do and separately force a fresh candidate to expose selection even when CI would skip it.
3. Repeat with the same isolated JVM processor edit at each path. Follow changed bytes through references to planned versions and Portal requests. Stage and deliver the proposed repeatable workflow locally, then plan from its published record in a fresh checkout.

## Constraints and acceptance evidence

- Hold revision, targets, versions, OS, toolchain and signing conditions fixed. Model the actual runner paths from the consumer workflow. Label any exaggerated path difference as a probe. Force fresh compilation for the causal comparison so cached outputs cannot mask path dependence. Check ordinary cache reuse separately where it changes the answer.
- Compare exact digest, file and coordinate differences against the same-path control. Trace the first varying outputs and distinguish direct byte changes from propagated advances. A [KLIB warning](../../tools/fingerprint-plugin/README.md#investigate-a-klib-checkout-path-warning) alone establishes neither. Explain same-path variation before attributing differences to relocation.
- Success means zero uploads for unchanged inputs and the same five advances and one Portal project for the processor edit as in the [control](../selective-publication-ideas.md#planned-and-delivered-versions). Verify the mixed consumer. If paths matter, compare a stable checkout layout with feasible producer fixes. Verify source-map and debug source lookup for affected targets before recommending a compiler change. Do not suppress real published differences.

## Plan

1. Reuse the [earlier relocation evidence](../work_completed/TOOL-253-selective-comparison-handoff.md) where equivalent. Establish the controls and measure runner impact. Resolve unexpected differences here.
2. Document the verified runner recipe, limitations and exact extra uploads in the [release notes](../selective-publication-ideas.md). Replay without investigator caches, hand-edited manifests or disposable path rewriting.

## Decision before archive

State whether ordinary runner layouts work as configured, require a reproducible path or require producer changes. Recommend the least restrictive verified option preserving detection and debugging. If none qualifies, identify exactly where the owner must stop. Ask RoB which constraint or change to adopt and record the choice before closing. For each needed change write a delivery card naming the owner, the two-path reproduction and the consumer check. If no change is warranted, link the working procedure and evidence. A warning or list of possible flags leaves the card active.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations following the fixed-path TestMints replay. A path change between releases is distinct from changing inputs between planning and staging in [TOOL-250](TOOL-250-selective-plan-inputs.md).
