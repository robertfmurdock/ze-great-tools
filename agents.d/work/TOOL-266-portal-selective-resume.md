# TOOL-266 — Publish and resume one selected Portal project

**Work card protocol: 7**

## Goal

Let a producer publish just the advancing plugin project after every Central group verifies, then recover without repeating Central. Today included publish can run Portal before Sonatype close.

Incubate as a compatible opt-in for the [v6 transition](TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure the packaged composite for approved selective delivery. Use complete signed file-backed Maven delivery as the independent starting control. Require completion across builds before invoking the selected project’s real `publishPlugins` integration.
2. Save the attempt, publisher identity, project, full ID set and version outside the runner. Resume from that state and service evidence. Distinguish explicit rejection without publication from a pending or unknown submission.
3. Retrieve the implementation and marker group independently into the Portal snapshot. Apply the configured delivery verifier before proof. Preserve a precise stop for incompatible real markers under strict policy.

## Constraints and acceptance evidence

- Exercise the packaged task graph with controlled publisher responses and local readback endpoints. Observe the project request and ordered effects. A late Central failure in another build prevents every Portal write. Action rejection then confirmed nonpublication allows one Action retry and zero Maven repeats. Repeat with Logs advancing alone. Minspy and pause send no Portal requests.
- Pending review, 404 after acceptance, partial groups and conflicting versions never authorize another write. Show delayed success after restart, bounded stop and exact reconciliation evidence. Include a successful next plan with strict compatible files and refusal for the observed incompatible marker.
- Use the existing strict verifier independently of [TOOL-263](../work_completed/TOOL-263-portal-marker-evidence.md). Use any approved new mode when available. A task that merely copies files cannot establish publisher integration.

## Plan

1. Deliver selection and ordering on the actual plugin task path using local transport boundaries. Establish what the publisher exposes and document any required owner confirmation.
2. Deliver recovery and independent snapshot retrieval. Keep trust decisions with the verifier and reuse any landed Central adapter.
