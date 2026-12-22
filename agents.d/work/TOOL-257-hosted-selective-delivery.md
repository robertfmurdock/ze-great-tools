# TOOL-257 — What can a release owner safely deliver and resume on hosted services?

**Work card protocol: 7**

## Goal

Give RoB a go or hold decision for moving the [local selective workflow](../selective-publication-ideas.md#releasing-the-two-plugins-independently) to Maven Central, Gradle Plugin Portal and GitHub Releases. Determine what a release owner can run today, how to recover partial success and what must ship before enabling it. RoB owns rollout and any change to release policy or credentials.

## Flow

1. Start from a published uniform tag on a clean runner. Trace how the owner obtains the previous record, proof and actual destination files for capture or planning. Account for the persistent staging directory and destination snapshots assumed by the [root workflow](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout).
2. Follow one processor release from stable verification through plan, approval, staging, tag, Central submission and close, Portal publication and GitHub draft assets. Establish actual ordering, authentication and what each success response proves. Include a library-only release with no Portal work and the paused path.
3. Resume on a fresh runner after partial success. Trace independent consumer visibility of both plugin IDs and the umbrella, publication of the trusted record and the next clean plan.

## Constraints and acceptance evidence

- Use current official service documentation, existing code and available release evidence. Cite each material contract and date. Exercise local simulations only. No live writes, provisioning, secrets or changes to release gates. Distinguish documented guarantees, observed behavior and assumptions. Local copies cannot establish hosted visibility.
- For each boundary record the caller, durable state, credentials, retry identity, readback, proof and safe next command or stop condition. Reconcile actual hosted artifacts with what [verified capture](../work_completed/TOOL-247-verified-release-baseline.md) expects, including signatures, markers and retained versions. Explain how a clean runner obtains each required input without manual reconstruction.
- Exercise an ambiguous Central submission, Central success followed by Portal failure, delayed visibility and failed GitHub asset transfer after delivery. Contrast a missing upload with a conflicting version. Show what prevents duplicate publication, overwrite and promotion of an incomplete or unverified baseline. Include the evidence required to resume after a stop. Use [local retry](../work_completed/TOOL-248-selective-release-delivery.md) as a control.
- Trace any proposed recovery through the next owner's ordinary entry point. Count requests, persistent storage and manual handoffs. Preserve approval, pause, snapshot and credential boundaries. Surface any essential external check as soon as identified with its owner, timing and decisive observation.

## Plan

1. Map the supported Gradle path to the three hosted contracts and available evidence. Resolve discrepancies and recovery questions here. Identify the first unsupported operation on each path.
2. Publish a destination-by-destination readiness and recovery table in the [release notes](../selective-publication-ideas.md). Separate safe actions today from proposed changes. Include the exact last safe step for every hold.

## Decision before archive

Recommend go only for paths with evidence of correct delivery, recoverability and a trustworthy next baseline. Missing essential hosted evidence means hold for that path. State what would lift it. Write independently usable delivery or bounded verification cards for concrete gaps, including any work done only by the investigator. Name the acceptance signal and who can obtain it. If the existing path suffices, link its reproducible instructions. Ask RoB for the rollout decision while the evidence is fresh and record its scope and rationale here. Keep unanswered choices active. A decision to hold can conclude this assessment without waiting for a live release.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations after [TOOL-254](../work_completed/TOOL-254-testmints-selective-release-rehearsal.md). Local destinations and simulated services leave hosted behavior open. This card authorizes no rollout.
