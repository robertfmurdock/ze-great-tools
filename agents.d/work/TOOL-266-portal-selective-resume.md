# TOOL-266 — Resume Portal publication after Central delivery

**Work card protocol: 7**

## Goal

Let the owner deliver one approved plugin project without republishing completed Maven versions or unrelated plugins.

Proposed after the [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery). RoB holds both paths. Preserve ordinary releases, snapshots, approval, pause and credential boundaries.

## Flow

Require verified Central completion for every build before publishPlugins. Persist publisher identity, project, IDs and candidate. Reconcile pending status and read actual marker and implementation groups from the Portal before returning evidence.

## Constraints and acceptance evidence

With simulated services reject Action after Central succeeds. Restart on clean state, submit only Action on confirmed absence, poll without resubmission on pending or delayed reads and stop on partial or conflicting groups. Exercise Logs independently and zero submissions for Minspy or pause. Preserve strict proof failure for incompatible markers until policy resolves it.

## Plan

Separate the Portal task from the included publish → close ordering in a disposable composite and verify the barrier.
