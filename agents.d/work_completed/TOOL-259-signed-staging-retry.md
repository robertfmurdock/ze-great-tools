# TOOL-259 — Resume signed staging after Gradle signs again

**Work card protocol: 7**

## Goal

Compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). Let a release owner retry without restoring generated signing outputs by hand. Approved in RoB's [workflow decision](TOOL-255-signed-selective-release.md). Preserve unsigned retry and ordinary publication.

## Flow

1. Repeat the approved request with the plan, staging repository, local evidence and trusted signing configuration intact.
2. At [candidate reuse](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt), validate the original staged files and unchanged producer payloads. Distinguish a newly valid signature from changed content or signer. Preserve the completed version.
3. Deliver verified pairs, complete missing work and verify replay. Document the required surviving state and refusal cases. Coordinate signer policy with [TOOL-258](../work/TOOL-258-signed-delivery-evidence.md).

## Constraints and acceptance evidence

[Signed rehearsal](../selective-publication-ideas.md#signed-selective-release) found exact input hashes include time-dependent signatures. Extend interrupted staging with a signed publication. Force regeneration at a different signing time, establish equal payloads and unequal valid signatures, then require successful retry without changing staged bytes or timestamps. Verify destination signatures independently and repeat with zero uploads. Reject changed payload, changed staged signature or unauthorized signer. Do not exclude files by suffix alone.

## Outcome and component map

1. Follow [Retry after Gradle signs again](../../docs/fingerprint-plugin-bom.md#retry-after-gradle-signs-again). [Composite participation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) passes the explicit public keyring into [StagingPlan](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt).
2. StagedCandidate keeps exact hashes for the plan, inventories, payloads and entire staged version. [StagingSignatures](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagingSignatures.kt) matches signed producer payloads to inventory roles by digest and count. Only verified producer signatures use keyring digest, signer fingerprint and payload digest in place of their file hash. Omitting the option preserves exact comparison.
3. Existing delivery runs with Gradle's current signing outputs. TOOL-258 still owns destination and retained signature policy. No hosted service was exercised.

## Test walkthrough

[RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt)

- `regenerated signatures resume interrupted staging and deliver once without rewriting the platform` interrupts the approved request after the platform. Deleting the producer POM signature and crossing its signing second reproduced the old conflict. Retry now preserves every staged byte and timestamp with equal POMs and unequal valid signatures. Independent gpgv checks cover both POMs and ten local Maven and simulated Portal pairs. Replay skips three staging tasks and uploads nothing.
- `signed replay rejects staged signature edits, changed producer payloads and an unauthorized signer` keeps a staged signature valid after a newline edit. Exact evidence rejects it. A changed POM fails payload comparison and a second key fails verification. Each blocks delivery.
- `retry finishes an interrupted plugin upload without rewriting the platform and replay skips both` continues to cover unsigned staging and consumer resolution.

## Execution log

- 2026-12-22 — RoB approved this scope in TOOL-255. Loss of the plan or local candidate evidence remains out of scope.
- 2026-12-22 — Testmints and whole-change review kept real Gradle signing and local delivery together because a digest comparison alone misses publication inputs and replay. Focused runs took 12.7 s and 1.9 s. Independent read-only review (~10 s, token count unavailable) prompted explicit staging skip and valid-but-edited proof assertions. Rechecked both scenarios and the exact unsigned path. IDEA formatting and inspections found no guide changes needed.
