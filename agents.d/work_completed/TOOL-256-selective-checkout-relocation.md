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

## Outcome

RoB requires checkout portability. The current producer fails that requirement. Hosted defaults cannot guarantee the fixed root used in the [local control](../selective-publication-ideas.md#fresh-runners-and-checkout-paths). Hold rollout until portable outputs preserve debugging and pass the release and consumer checks. No compiler setting or workflow change approved.

## Component map

The consumer workflow compares the tag aggregate before version calculation. [TOOL-260](../work_completed/TOOL-260-selective-aggregate-handoff.md) preserves that verification pair. The Kotlin compilations supply KLIBs and module checksums to the planner. [TOOL-262](../work_completed/TOOL-262-portable-klib-output.md) owns portable bytes and source lookup. [TOOL-261](../work_completed/TOOL-261-selective-js-packaging.md) covers broad staging through npm resolution, delivery and retry.

## Evidence walkthrough

The [uncached matrix and cache control](../selective-publication-ideas.md#fresh-runners-and-checkout-paths) separate the mixed aggregate mismatch from 80 changed KLIBs and 25 reference advances. Only A completed the processor release, [independent consumer](../selective-publication-ideas.md#how-to-verify-the-result) and fresh replay. The compiler probe establishes equal inventories only. Review covered the local handoff, provider constraints and follow-up acceptance checks. No production or test changes.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations following the fixed-path TestMints replay. A path change between releases is distinct from changing inputs between planning and staging in [TOOL-250](../work/TOOL-250-selective-plan-inputs.md).
- 2026-12-22 — Against the grouped 1.2.4 baseline, fresh A selected 0 unchanged and 5 edited, B selected 105 and 107. B edited stopped after 34 staging uploads. Preserving the pre-plan aggregate fixed a separate same-path mismatch. A delivered five, passed the mixed consumer and replayed with zero uploads. The relative-base probe made inventories identical across paths but selected 105 against the old release. Source lookup remains unverified. RoB asked about tradeoffs and provider guarantees. No policy selected.
- 2026-12-22 — After reviewing hosted workspace guarantees RoB explicitly agreed in chat to require checkout portability. This closes the investigation and leaves implementation with the delivery cards.
