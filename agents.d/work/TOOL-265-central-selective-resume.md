# TOOL-265 — Resume selected Central deployments by attempt

**Work card protocol: 7**

## Goal

Let an owner deliver only approved Maven coordinates and identify the exact point at which an interrupted deployment can safely continue.

Proposed after the [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery). RoB holds both paths. Preserve ordinary releases, snapshots, approval, pause and credential boundaries.

## Flow

Use frozen signed inputs and the existing Sonatype authority. Persist each included build’s intent, service identity and status outside the runner. Reconcile initialization, upload, close and release separately. Return independently downloaded evidence before any downstream publication.

## Constraints and acceptance evidence

Use local service doubles for two processor build groups and one library group. Lose each response and restart. Unknown identity or conflicting bytes must stop without duplicate submission or close. Exercise delayed reads, failed validation and one completed group. Verify full retained coverage and zero initialization or close on pause. Document any endpoint or credential decision for RoB before adoption.

## Plan

Map Nexus repository discovery to the available deployment identity. Demonstrate an unambiguous match or safe stop before choosing an adapter.
