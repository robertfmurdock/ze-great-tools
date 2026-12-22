# TOOL-265 — Deliver and resume selected Central publications

**Work card protocol: 7**

## Goal

Let a release owner submit approved signed Maven publications through the packaged Gradle workflow and recover a partial deployment. The [current guard](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) skips HTTPS uploads.

Incubate as a compatible opt-in for the [v6 transition](TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure an opt-in Central destination on a Maven-only composite. From `planSelectivePublication` run approved `release`. Submit only the frozen advances, grouped by build, using the existing Sonatype authority. Keep ordinary bulk tasks and close finalizers out of that path.
2. Persist intent and repository or deployment identity to a caller-owned durable location before proceeding between effects. Provide an explicit resume operation that reconciles each group with the service after runner loss.
3. Read assigned payloads and signatures independently from the public repository into a fresh snapshot. Allow downstream work only after all groups and retained versions verify.

## Constraints and acceptance evidence

- Exercise the production adapter against local service endpoints from a packaged consumer. One library group completes and feeds the next plan. For two groups complete one, interrupt the other and resume without resending the first. Compare submitted files and counts with the approved set.
- Lose replies at initialization, upload, close and release. Recover uniquely attributable progress. Ambiguous identity, failed validation, conflict or delayed public reads cannot trigger blind resubmission or proof. Show the evidence needed to continue after each stop. Pause sends zero writes including initialization and close.
- Use ordinary signed local stage and a persistent directory for independent delivery. A status interpreter alone cannot satisfy this card.

## Plan

1. Exercise a successful selected upload first. Resolve Nexus discovery and close semantics against the [service contracts](../selective-publication-ideas.md#readiness-and-recovery-by-boundary) here. Ask RoB before changing endpoint policy or authority if the current route cannot work.
2. Deliver fresh-invocation recovery and public readback through the same adapter. Document supported transitions and any irreducible manual reconciliation.
