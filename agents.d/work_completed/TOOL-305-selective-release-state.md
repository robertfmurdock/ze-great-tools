# TOOL-305 — Preserve selective release state during configuration

**Work card protocol: 8**

## Goal

Fingerprint users can inspect a selective release graph without disturbing their last delivery record. A real release must still prevent prior evidence from certifying a new attempt.

## Flow

The consuming build calls [selectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt). Gradle selects release tasks and validates inputs. Execution must invalidate stale delivery evidence before it could be reused and leave valid recovery paths intact.

## Constraints and acceptance evidence

Seed prior evidence and show that graph inspection preserves its bytes. Exercise the execution boundary for stale evidence with existing local tests. Preserve approval, recovery and failure semantics. No live publication, real credentials or extra release rehearsal.

## Outcome

[Root release wiring](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) schedules preparation for policy-controlled delivery. The task removes prior proof and validates the previous delivery before staging writes, tagging or resuming Portal delivery. [Draft publication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) requires successful publication in this invocation as well as a proof file. No new caller step is required.

**Independent review** — A read-only reviewer independently identified the risk of excluding staging in about 30 seconds, token usage unavailable. The direct preparation dependency on release and tag protects that route. The exclusion cases and publication guard were subsequently reviewed by the coordinator.

## Execution log

- [Root selective publication scenarios](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) seeded a prior delivery. During a dry run the previous code removed it, yielding null instead of the recorded text. Earlier skipped-release coverage started without proof and only checked its final absence. The extended example observes the same proof after preview and after a held release even with staging excluded.
- The first execution-only change allowed preparation to be excluded. The test checks that this stops before staging or tagging. Requesting upload while excluding release and publish also reproduced a draft receiving old proof. The new case requires upload to be skipped and the draft to remain empty.
- Verification uses local TestKit fixtures. No hosted uploads, registry writes or real release were attempted.
- All 35 root selective publication tests passed, including missing-signature replay, paused delivery and Central and Portal recovery. The two additional exclusion cases took under one second together. Non-release planning still invalidates staging.txt independently.
