# TOOL-190 — Assess Digger tag verification for the January register

**Work card protocol: 7**

## Goal

Give RoB a complete record for deciding the default and separately whether callers need an opt-out. [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md) implemented opt-in verification. Preserve current-major omission and explicit false.

Deliver a self-contained tag verification entry in the [January register](TOOL-156-january-major-removals.md#possible-default-changes).

## Flow

A CLI or Gradle caller requests current or all credits with a missing local release tag. Local mode can silently move credit. Verification compares the publisher inventory before reporting. Carry evidence for both paths into [TOOL-156](TOOL-156-january-major-removals.md#possible-default-changes), which owns any release change.

## Constraints and acceptance evidence

Identify the earliest verified distributions for each adapter. Compare omitted, explicit false and required verification with a missing tag, restored tag and unavailable publisher. Record migration flags, observed attribution and connectivity costs, and outstanding evidence. A local consumer can establish behavior while public availability remains unknown. Keep default timing and permanent opt-out as separate owner decisions.

## Plan

1. Reconcile the implementation and January register with reciprocal references and the exact scope of RoB’s direction.
2. Record consumer evidence and unresolved questions without changing behavior or authorizing a release.
3. Check that a release maintainer can use the entry alone to try both modes, identify which distributions were verified and see which decisions remain open.

## Execution log

2026-12-21 — At 08b2cb03 the register calls for implementation links in both directions. It lists Digger’s storyId migration but omits tag freshness. The [rollout correction](../failure-log.md#tool-182) and [attribution assessment](../failure-log.md#tool-181) explain why neither a mandatory check today nor a permanent bypass follows from the staged proposal.
