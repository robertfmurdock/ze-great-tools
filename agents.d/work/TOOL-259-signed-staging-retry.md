# TOOL-259 — Resume signed staging after Gradle signs again

**Work card protocol: 7**

## Goal

Proposed compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). Let a release owner retry without restoring generated signing outputs by hand. Pending RoB's [workflow decision](TOOL-255-signed-selective-release.md). Preserve unsigned retry and ordinary publication.

## Flow

1. Repeat the approved request with the plan, staging repository, local evidence and trusted signing configuration intact.
2. At [candidate reuse](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt), validate the original staged files and unchanged producer payloads. Distinguish a newly valid signature from changed content or signer. Preserve the completed version.
3. Deliver verified pairs, complete missing work and verify replay. Document the required surviving state and refusal cases. Coordinate signer policy with [TOOL-258](TOOL-258-signed-delivery-evidence.md).

## Constraints and acceptance evidence

[Signed rehearsal](../selective-publication-ideas.md#signed-selective-release) found exact input hashes include time-dependent signatures. Extend interrupted staging with a signed publication. Force regeneration at a different signing time, establish equal payloads and unequal valid signatures, then require successful retry without changing staged bytes or timestamps. Verify destination signatures independently and repeat with zero uploads. Reject changed payload, changed staged signature or unauthorized signer. Do not exclude files by suffix alone.

## Plan

1. Confirm the workflow with RoB. Exercise reuse and subsequent delivery together so the owner needs no manual copying or signing step.

## Execution log

- 2026-12-22 — Proposed from TOOL-255. Loss of the plan or local candidate evidence remains out of scope.
