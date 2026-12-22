# TOOL-258 — Verify signed selective delivery against trusted keys

**Work card protocol: 7**

## Goal

Opt-in for release owners under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). Detect missing or invalid publication signatures without a separate manual audit. Preserve unsigned callers and ordinary publication. Approved in RoB's [workflow decision](TOOL-255-signed-selective-release.md).

## Flow

1. The owner identifies trusted public keys independently of the repositories. Derive required detached signatures from selected payload roles, including descriptors and markers. Keep signing time out of selection.
2. Verify actual staging and destination pairs at uniform capture, previous delivery validation and approved delivery, including retained files and skipped uploads. Bind the verified evidence to the release and signer policy. Never promote unsigned evidence implicitly.
3. Report the destination, coordinate and file on failure. Withhold successful proof and draft publication. Document onboarding, historical keys, and how to resume after restoring trusted material.

## Constraints and acceptance evidence

[Signed rehearsal](../selective-publication-ideas.md#signed-selective-release) exposed a gap because the delivery inventory omitted signatures. Extend the local root scenario with a signed marker and implementation. Remove a retained destination JAR signature, then substitute its POM signature and separately a signature from an untrusted key over the correct JAR. Each must prevent acceptance even when every payload hash matches. Valid signatures must permit unchanged replay with no uploads. Verify unsigned compatibility.

## Outcome

[Verify signed delivery](../../docs/fingerprint-plugin-bom.md#verify-signed-delivery) with `-PselectiveDeliveryKeyring`. Use a dedicated export containing current and historical public keys. Changing the export requires fresh uniform capture. The existing staging-only option and unsigned defaults remain available.

## Component map and test walkthrough

The [root scenarios](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) use ordinary Gradle signing with disposable keys and local Maven and Portal snapshots.

1. **Capture.** [SelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) passes the configured keyring to [DeliveryEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt). Inventory roles determine the required files. [StagingSignatures](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagingSignatures.kt) invokes gpgv for each pair. The signed header binds the release record and keyring by digest. Unsigned headers cannot satisfy that comparison.
2. **Previous delivery.** [PublicationEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) checks before selection and [RootSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) repeats verification before staging. In `signed delivery requires a trusted signature on the retained plugin jar before replay`, a missing Central signature and a POM signature block release after planning. An untrusted signature over the unchanged JAR blocks planning. Restoration permits zero uploads and a draft with both expected digests. Removing the staged marker signature on retry blocks acceptance and clears local proof.
3. **Approved delivery.** [SelectiveDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) checks existing destinations before skipping uploads and verifies the full set before writing proof. `regenerated signatures resume interrupted staging and deliver once without rewriting the platform` independently checks ten delivered pairs and zero replay uploads. `signed replay rejects staged signature edits, changed producer payloads and an unauthorized signer` uses staging-only trust. `plugin delivery waits for approval and retries only the failed Portal request before replay` exercises unsigned delivery.

## Execution log

- 2026-12-22 — RoB approved this scope in TOOL-255. Hosted visibility remains separate.
- 2026-12-22 — Reproduced planning success with a missing retained signature. Kept delivery opt-in separate so staging-only callers can still use unsigned evidence. A failed marker retry exposed stale local proof, now invalidated before release validation and replanning.
- 2026-12-22 — Testmints and whole-change review replaced a second release cycle with an unchanged uniform baseline. Real signing and root task execution cover skipped uploads, proof lifetime and draft gating that a verifier unit test cannot observe. Gradle review kept the keyring as an optional file input with path sensitivity NONE. IDEA formatted and inspected the guide. Verification remains local.
