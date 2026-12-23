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

## Outcome

Run the [owner rehearsal](../../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries) from the Tools checkout. The packaged integration works locally. Keep hosted delivery on hold under the [adoption checklist](../selective-publication-ideas.md#hosted-acceptance-at-adoption). RoB reserved the rollout decision until owner evidence is available, no earlier than Tools v6.

## Component map and test walkthrough

The opt-in [Gradle task](../../tools/fingerprint-plugin/build.gradle.kts) supplies both plugin JARs to [CompositeRecoveryTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt) — `each release resumes the fourth GitHub upload and the library successor retains both plugin versions after Action recovery`.

1. The [composite](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/build.gradle.kts) signs uniform publications in its included builds and captures the baseline. For this and both subsequent tags, the [local GitHub service](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/gh) interrupts transfer four. No release is visible at that point. A fresh Tagger build runs only validation, upload and publish. Per-version logs require only the proof to transfer again, all four draft reads, one promotion despite a lost reply and all four published reads. Registry counts stay unchanged.
2. The processor edit exercises protected delivery. [SelectiveAttempt](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveAttempt.kt) checks the pushed tag on resume. In [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt), `fresh checkout requires a pushed tag for resume but first delivery pushes only the candidate` rejects a local-only tag and accepts it after push. The composite checks each stop reason and absent proof, then exact Central uploads and Action requests through recovery.
3. The library edit uses ordinary approved delivery from the mixed tag. Only library and umbrella advance. [Consumer builds](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/consumer.gradle) must print the new processor output with first the old and then the new library, plus independent Logs output. The final clone must find 1.0.2, match the aggregate and build 1.0.3-SNAPSHOT.

## Execution log

- 2026-12-22 — RoB clarified the earliest TestMints adoption point and asked for deliverable follow-ups. The original live-only plan left nobody responsible for connecting the packaged tools before adoption. This card now owns that integration. The release owner retains the live checks at adoption.

- 2026-12-22 — Connected packaged Tagger and Fingerprint, [protected restore](../work_completed/TOOL-264-restore-selective-release.md), [Central](../work_completed/TOOL-265-central-selective-resume.md), [Portal](../work_completed/TOOL-266-portal-selective-resume.md) and [strict marker verification](../work_completed/TOOL-263-portal-marker-evidence.md). The owner can run the two-registry rehearsal before adoption or after plugin upgrades. It uses generated signing material, direct uniform Gradle publication to distinct file repositories and local Git. The Portal service models compatible files by exposing Central's submitted bytes on activation. GitHub supplies complete sets atomically to the reader. This establishes neither independent hosted provenance nor draft verification.
- Defect escape — The separate restore and publisher tests never resumed a protected Portal attempt with a missing remote ref. The first integrated run completed publication even with that ref deleted. Protected resume now requires the matching pushed tag. The focused Git regression distinguishes a matching local tag from a pushed one. Losing the second Central initialization reply also exposed Maven-only recovery advice on the composite. The rehearsal checks the command in the failure and runs it on a fresh clone.
- The opt-in rehearsal checks pause, ambiguous identity, rejection, delayed visibility and a changed unsigned marker before accepting compatible reads. Each failure must leave no proof. Central receives two groups then one, with exact payload, signature and checksum multiplicities. Action receives one rejection then a confirmed retry and activation. The library edit advances only library and umbrella. Four isolated offline builds exercise both IDs across the two releases. Action generates the annotation processor request. The consumer compiles and reads its generated Java field. Logs supplies a separate logging task. These sample plugins do not exercise TestMints itself.
- TestMints and Gradle review — Kept the pushed-tag rule in the existing Git test and the ordinary Portal case in check. Extending the latter with protected recovery took 14.7 s warm versus 7.0 s before. The separate release-owner task took 50.9 s with real annotation processing and isolated consumers. It exercises handoffs across Gradle invocations that a direct policy test cannot observe. A patch commit with unchanged production inputs now distinguishes the forced snapshot from an empty commit window. IDEA inspections and relative link verification passed.

- 2026-12-22 — Reviewed f6645d05 and the processor draft handoff in 8ef186e3. Direct publication of uniform and library sets bypassed Tagger and produced no uniform transfer log. Reused the [verified draft workflow](../work_completed/TOOL-267-verify-release-draft.md) for all three. TestMints review added checks for premature publication and draft reads. Gradle review confirmed the fresh builds remain opt-in. The full rehearsal took 50.9 s against a previous 53.8 s sample. Direct file moves cannot exercise protected retries. IDEA found no guide issues. No hosted writes.
