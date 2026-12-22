# TOOL-266 — Publish and resume one selected Portal project

**Work card protocol: 7**

## Goal

Let a producer publish just the advancing plugin project after every Central group verifies, then recover without repeating Central. Today included publish can run Portal before Sonatype close.

Incubate as a compatible opt-in for the [v6 transition](../work/TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure the packaged composite for approved selective delivery. Use complete signed file-backed Maven delivery as the independent starting control. Require completion across builds before invoking the selected project’s real `publishPlugins` integration.
2. Save the attempt, publisher identity, project, full ID set and version outside the runner. Resume from that state and service evidence. Distinguish explicit rejection without publication from a pending or unknown submission.
3. Retrieve the implementation and marker group independently into the Portal snapshot. Apply the configured delivery verifier before proof. Preserve a precise stop for incompatible real markers under strict policy.

## Constraints and acceptance evidence

- Exercise the packaged task graph with controlled publisher responses and local readback endpoints. Observe the project request and ordered effects. A late Central failure in another build prevents every Portal write. Action rejection then confirmed nonpublication allows one Action retry and zero Maven repeats. Repeat with Logs advancing alone. Minspy and pause send no Portal requests.
- Pending review, 404 after acceptance, partial groups and conflicting versions never authorize another write. Show delayed success after restart, bounded stop and exact reconciliation evidence. Include a successful next plan with strict compatible files and refusal for the observed incompatible marker.
- Use the existing strict verifier independently of [TOOL-263](../work_completed/TOOL-263-portal-marker-evidence.md). Use any approved new mode when available. A task that merely copies files cannot establish publisher integration.

## Outcome

[Local signed Portal rehearsal](../../docs/fingerprint-plugin-bom.md#rehearse-a-selected-plugin-portal-project-locally) is available for [integrated verification](../work/TOOL-268-hosted-selective-verification.md). No hosted writes, authority change or change to strict marker policy. Keep the approved plan and workspace or restore them before recovery.

## Execution log

- 2026-12-22 — Inspected Plugin Publish 2.2.1. It handshakes per ID, uploads shared artifacts once and activates per ID. A task failure supplies no durable rejection guarantee. Require owner confirmation against the exact intent and absent files before one retry. Only loopback with dummy publisher credentials is enabled. The controlled server reports artifacts already uploaded. No remote OAuth, artifact PUT, review history or real propagation claim.
- Packaged local rehearsals before shortening the suite exercised pause, late 404 on another build's retained Central file, Logs alone, library-only delivery, same-version replan refusal, partial then disappearing files, successful activation followed by 404, later visibility and an all-retained next plan. Changed marker metadata with no signature reported both defects. Redirecting the target from version 2 to 3 named both coordinates. The compatible files were simulated.
- Independent review (about a minute, tokens unavailable) prompted binding resume to the saved Central record, checking implementation coordinates, remembering positive reads and checking fresh marker bytes before snapshot replacement. The disappearing-file case reproduced an extra request before the fix. Reviewed the resulting flow, Gradle task dependencies, TestMints scenarios and Kotlin data flow. IDEA formatting and inspections passed for the guide.
- RoB requested cheaper examples after three packaged tests took about 36 s. He chose one packaged journey (7.4 s alongside 6.3 s for the existing Central recovery case) and six direct tests (0.063 s). Observing Central at handshake and serving files on activation saved two invocations compared with the 9 s combined journey. A standalone run of the packaged test took 21 s including startup. The broader rehearsals above are historical evidence. A journal-only suite would miss real publisher requests and Gradle ordering.

## Component map and test walkthrough

1. [Root selection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) binds the test ports to planning and routes approved release or resume to [Central delivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralDelivery.kt). The selected tasks depend on verified Central reads. [PortalDeliveryTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PortalDeliveryTest.kt) covers “advancing Logs selects both its IDs together and leaves Action alone” and “advancing only Minspy selects no Portal project”.
2. [Publisher guard](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PortalDelivery.kt) checks declarations and the loopback target. [PortalAttempt](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PortalAttempt.kt) persists intent and evidence. PortalDeliveryTest reopens the directory for “pending submission cannot be retried just because nothing is visible”, “a confirmed rejection permits one retry and cannot be reused for its replacement”, “acceptance blocks resubmission even with contradictory owner confirmation and 404 reads” and “a partial group blocks retries even after the visible file disappears”.
3. [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) runs “selected Action waits for Central then retries a rejected publication without repeating Maven uploads”. [LocalPortal](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/LocalPortal.kt) observes the Central snapshot and retained read at the first handshake. Expect two Action handshakes, one activation, unchanged Maven upload history and public downloads matching the proof including signatures. Fresh files pass [strict verification](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) before the final pair is usable.
