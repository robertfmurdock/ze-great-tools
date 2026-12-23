# TOOL-280 — Describe selective publication failures without rebuilding the composite for each decision

**Work card protocol: 7**

## Goal

Fingerprint maintainers can run and understand an individual planning, staging or delivery rule without replaying unrelated releases. Reduce repeated Gradle invocations in [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) while preserving the evidence that a real composite can safely publish and recover. Keep supported APIs, release behavior and defaults unchanged.

## Flow

1. A release owner runs `planSelectivePublication` against a previous release. Each Maven owner receives an advance or retain decision. Strict planning also records authored inputs.
2. `stageSelectivePublication` rechecks the plan before writing. A changed retained input must stop even an independent advance. Replanning must pick up the new artifact.
3. An approved `release` stages dependencies in order and delivers selected publications. After a lost reply, `resumeSelectiveCentral` uses saved evidence and remote state to decide which writes are safe. Portal delivery waits for Central. A retry must leave completed uploads alone and produce proof only after verification.

## Constraints and acceptance evidence

- Follow [Testmints review](../context/TESTING.md#test-review). For each moved assertion, identify the starting state, action, observable result and plausible regression. Give independent refusals separate examples. Keep sequences together when evidence from the earlier attempt is what makes the retry meaningful.
- Exercise the real decision with ordinary Kotlin values, temporary files or local HTTP as appropriate. A lower-level check must still distinguish refusal, reuse and repeated writes. Verify the reason and the effects. Give every case fresh mutable state. Avoid reproducing production decisions in fixtures.
- Keep TestKit for Gradle input discovery, included-build wiring, ordering, finalizers, keyring forwarding and actual upload suppression. Preserve the fresh-runner handoff, exact request multiplicities and absence of premature delivery proof. Direct checks alone cannot establish these outcomes.
- Compare current XML timings and nested build counts before and after, including replacement suites. [TOOL-279](../work_completed/TOOL-279-fingerprint-test-boundaries.md) left 31 root scenarios taking roughly 32–42s locally. Separate startup noise from removed work. Explain expensive retained cases. Run focused tests and the repository check. No external publishing or additional rehearsal.

## Plan

1. Start with `central resumes the second build after lost replies without repeating writes`. It drives eight different stops through one release journey. Trace each to [CentralGroup](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralGroup.kt), [CentralService](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralService.kt) or [CentralDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralDelivery.kt). First demonstrate that conflicting uploaded bytes stop recovery before another write. Then isolate ambiguous discovery, failed validation and delayed public reads at their owners. Evaluate reuse of [LocalCentral](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/LocalCentral.kt) across source sets before adding fixture infrastructure. Keep one real interrupted composite recovery proving paused delivery writes nothing, the first build stays complete and the resumed second build supplies the exact proof.
2. Review strict staging and candidate guards. Exercise saved versus current input differences through [verifySelectiveInputs](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveInputs.kt) where that captures the rule. Preserve real resource and generator discovery, file-tree membership, parallel refusal before writes and the change from retain to advance after replanning. A row comparison cannot prove Gradle supplied the right rows.
3. Review delivery authorization and retries against existing [PortalDeliveryTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PortalDeliveryTest.kt) and [SignedReplayTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/SignedReplayTest.kt). Keep Central-before-Portal ordering, the rejected request followed by an authorized retry, and proof that Maven uploads did not repeat. Remove redundant setup only after accounting for every distinct observation.
4. Organize remaining integration examples by caller intent. Replace the combinations of flags in `changePlatformAfterUniformRelease` with focused setup where it clarifies the starting release. Keep decisive inputs and the action visible in each example. Validate each slice independently and review the combined change for duplicated fixtures and lost handoffs.

## Execution log

- Follow-up requested after TOOL-279. The previous refactor showed why the boundary matters. An edited signature could fail on byte evidence even if the staging keyring were missing. The untrusted producer case stayed in TestKit to catch that wiring regression.
