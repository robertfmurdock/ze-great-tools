# TOOL-145 — Deploy a validated selective Maven release plan

**Work card protocol: 6**

## Goal

Let the maintainer opt into selective publication through the existing stable release entry point and return to full publication at a fresh version. Keep full publication as the default pending a maintainer decision.

## Flow

1. Today the [Tools release](../../tools/build.gradle.kts) selects all Maven publish tasks. In selective mode the [root release](../../build.gradle.kts) requires the [preview plan](../work_completed/TOOL-144-preview-selective-publication.md) for the current inputs and Tagger version. Accept selective and full recovery plans through the same preflight. Reject missing, stale or incompatible plans before any writes. Deployment never chooses recovery independently.
2. Reuse the [rehearsed version assignment and metadata checks](../work_completed/TOOL-148-rehearse-selective-publication.md). Map the plan's additions to publication tasks, keeping Portal and Central distinct. Skip Central staging when there are no Central additions.
3. Use the same plan for the [release version record](../work_completed/TOOL-143-release-publication-versions.md). Deployment cannot add, drop or reassign a coordinate independently. Report a mismatch and stop.

## Constraints and acceptance evidence

- Compare the stable release task graph, staged files and version record with one plan containing both advanced and retained versions. Exercise marker and implementation selection, zero additions and a stale input. Verify no retained coordinate is uploaded again.
- Exercise the ordinary CI inputs and release graph with isolated destinations. Verify snapshots, aggregate Tagger behavior, GitHub downloads, npm and Dashboard remain unaffected.
- Rehearse the planner’s full recovery plan at a fresh stable version. Check the task graph, staged files and version record against every planned publication. Feed the resulting assets back to the planner and verify an unchanged module can be retained. Withhold the plan after a retrieval failure and verify zero publication writes.
- Document activation and rollback. No live upload as a test. Local evidence cannot establish remote acceptance. [TOOL-141](TOOL-141-retry-maven-publication.md) owns prior deployment repair.

## Plan

1. Map an explicit plan to stable publication tasks and verify the graph without writes. Enable the opt-in path only once the rehearsed metadata checks and version record consume those same decisions.
2. Validate the isolated release and rollback through the root entry point. Leave production activation to the maintainer.

## Execution log

- 2026-12-19 — The local consumer trial required retained versions before project evaluation. Merely filtering upload tasks left references to nonexistent versions.
- 2026-12-19 — Moved metadata generation and consumer verification to TOOL-148. Deployment owns the final preflight and task wiring.
- 2026-12-19 — The maintainer agreed that TOOL-144 selects full recovery. Deployment consumes that decision unchanged and preserves the existing release gates.
