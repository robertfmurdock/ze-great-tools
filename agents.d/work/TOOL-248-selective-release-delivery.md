# TOOL-248 — Deliver the selected publications through release

**Work card protocol: 7**

## Goal

Let a Gradle release owner use an approved plan to distribute exactly the selected Maven publications and Gradle plugins and capture what each destination received.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Today [local staging](../work_completed/TOOL-242-stage-selective-plugin-update.md) stops at a file repository. Connect verified additions to the consumer’s existing `release` lifecycle and configured destinations.
2. Preserve stable, snapshot, signing, approval and pause gates. Route advanced publications by owner and marker. A Maven success cannot stand in for Plugin Portal delivery.
3. Make the candidate record available to the draft and expose separate destination results bound to those assignments. Only verified deliveries qualify for the next baseline.

## Constraints and acceptance evidence

- Use a file-backed Maven destination and simulated Portal and GitHub boundaries. Inspect the actual selected tasks, candidate bytes and destination requests. A library-only change leaves the plugin alone. A plugin change selects its implementation and marker at the assigned version.
- Exercise a paused release and a failure after Maven succeeds. Neither claims complete delivery. A retry verifies prior success and targets only outstanding work. An unchanged replay publishes nothing.
- Keep the consumer’s credentials and policy at the existing boundaries. No live uploads. State precisely which hosted behavior the simulations leave unverified.

## Plan

1. Expose verified staged additions to ordinary Maven delivery with a per-destination result. Use the current plan and local staged files.
2. Connect plugin selection and partial retry to the release graph. Reuse [Tools’ distribution experience](../context/GRADLE_PLUGIN_ARCHITECTURE.md#release-on-the-commit-workflow) without assuming Tools coordinates.
3. Attach the portable [TOOL-243 record](../work_completed/TOOL-243-selective-release-record.md) and supply the evidence needed for [baseline verification](../work_completed/TOOL-247-verified-release-baseline.md).

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
