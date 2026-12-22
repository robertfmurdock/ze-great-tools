# TOOL-268 — Verify hosted selective recovery with a release owner

**Work card protocol: 7**

## Goal

Give RoB bounded evidence for a future rollout decision. This proposal grants no permission for live writes.

Proposed after the [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery). RoB holds both paths. Preserve ordinary releases, snapshots, approval, pause and credential boundaries.

## Flow

After separate authorization and offline recovery checks, the release owner observes one authorized uniform bootstrap, one processor release and one library-only successor. Record sanitized attempt IDs, status transitions, readback hashes, consumer resolution and next-run evidence.

## Constraints and acceptance evidence

Before promotion, use independent uncached Gradle consumers with Portal-only marker resolution for each ID and Central for the umbrella. Check generated processor and logging behavior, retained versions, trusted signatures and approved marker evidence. Observe visibility within an owner-agreed window. On timeout or ambiguity stop. Verify all four published assets and a clean next plan. Exercise interruption locally, use only separately authorized recovery on real services.

## Plan

Remain on hold. Before any live trial agree with RoB on scope, pause, credentials, quota, observation bound and stop authority. Report any untested transition explicitly.
