# TOOL-268 — Rehearse hosted selective recovery before TestMints adoption

**Work card protocol: 7**

## Goal

Give a release owner a supported composite workflow and a v6 adoption checklist. Prove the packaged components work together through the next release before asking for hosted access. RoB identified Tools v6 as the earliest TestMints use. Neither v6 nor this rehearsal authorizes rollout.

Use the [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) as the starting evidence. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Start from an ordinary composite with two plugin IDs, a processor, a library and an umbrella. Follow published setup instructions from scratch, including all CI declarations. Run previousVersion, aggregate comparison and calculateVersion. Preserve ordinary snapshot handling. Bootstrap a uniform signed baseline with four verified assets.
2. Verify a processor edit, export comparison, plan, approve and stage before tag. Deliver the selected Maven groups, then Action alone, then verify and promote the draft. Interrupt at each service boundary in separate runs. Resume explicitly from protected state on another runner.
3. Start again from the published mixed tag. Advance the library and umbrella with zero Portal submissions. Resolve both retained IDs and the umbrella independently and verify generated processor and logging outputs. Verify a clean next comparison and the ordinary snapshot decision.

## Constraints and acceptance evidence

- Deliver a runnable producer and consumer path using packaged plugins with only external services substituted. Start from the [worked composite](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout). Include all missing wiring in this card. Show the exact owner commands, credentials by role, requests, storage and handoffs. No investigator-only script, manual assignments, manufactured destination snapshots or disabled release guards.
- Demonstrate one complete compatible signed path. Repeat with the observed Portal marker shape and require the approved result or a strict stop. Verify pause, ambiguous Central submission, Central success then Portal failure, delayed reads and interrupted GitHub transfer. Check selected versions, no duplicate effects and no incomplete baseline. A normal rerun must not be forced into recovery.
- Update the [hosted acceptance checklist](../selective-publication-ideas.md#hosted-acceptance-at-adoption) with the verified commands and the remaining external checks. Local success closes only the integration work. It cannot establish hosted readiness. Preserve the hold pending owner evidence and a new decision.

## Plan

1. Start with the ordinary release and signed file-backed composite. Integrate each available packaged capability. Record specific missing operations against [restore](../work_completed/TOOL-264-restore-selective-release.md), [Central](../work_completed/TOOL-265-central-selective-resume.md), [Portal](../work_completed/TOOL-266-portal-selective-resume.md), [marker verification](../work_completed/TOOL-263-portal-marker-evidence.md) and [draft recovery](TOOL-267-verify-release-draft.md). Only the corresponding end-to-end checks need those capabilities. Do not duplicate them in the fixture.
2. Complete the clean-runner sequence with actual adapters against local services. Resolve integration gaps here. Verify another owner can follow the delivered instructions and identify every remaining live observation.

## Execution log

- 2026-12-22 — RoB clarified the earliest TestMints adoption point and asked for deliverable follow-ups. The original live-only plan left nobody responsible for connecting the packaged tools before adoption. This card now owns that integration. The release owner retains the live checks at adoption.
