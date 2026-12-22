# TOOL-263 — Verify hosted plugin markers independently

**Work card protocol: 7**

## Goal

Let a release owner evaluate actual Portal marker evidence for capture and reuse, including retained IDs.

Proposed after the [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery). RoB holds both paths. Preserve ordinary releases, snapshots, approval, pause and credential boundaries.

## Flow

Read both 12.8.0 marker pairs and implementation files from their respective origins. Report the exact signature and metadata differences. Present RoB with the trust tradeoff between requiring identical signed artifacts and separately authenticating the Portal mapping.

## Constraints and acceptance evidence

Reproduce both marker failures offline. Keep signed-v1 strict. Only with explicit policy approval, supply an opt-in versioned proof binding origin, marker hash, ID, version, sole implementation dependency and trusted signed implementation. Reject substituted targets, extra dependencies, changed retained evidence and missing required signatures at capture, resume and planning. If identical signatures remain mandatory, deliver the incompatibility report and stop rollout.

## Plan

Start with the public GET comparison in the assessment and get RoB’s decision before changing proof semantics.
