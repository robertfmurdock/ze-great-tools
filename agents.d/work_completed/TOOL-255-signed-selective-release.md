# TOOL-255 — Can a release owner resume a signed selective release safely?

**Work card protocol: 7**

## Goal

Decide whether a release owner can keep ordinary Gradle publication signing enabled through selective planning, delivery and retry. The [TestMints rehearsal](../selective-publication-ideas.md#releasing-the-two-plugins-independently) omitted signing. RoB owns the choice of supported workflow and any change to verification policy.

## Flow

1. Start with the [packaged root workflow](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) and a disposable signing key. Publish a uniform signed baseline, capture it and consume it from a fresh source copy.
2. Change the JVM processor. Plan and release through the ordinary signed publication tasks. Follow the advancing root, target, plugin implementation, marker and umbrella alongside the retained Logs pair.
3. Interrupt after one signed publication reaches staging. Rerun the same approved request with staging intact. Verify the delivered set independently and use its proof for an unchanged plan and replay.

## Constraints and acceptance evidence

- Local repositories and simulated services only. No personal keys or live credentials. Inventory the files ordinary publication signs. For every required signature verify the corresponding delivered bytes with the expected public key. Identify what capture, planning, retry and proof actually check.
- Measure whether signing identical inputs again changes signatures, selection or retry. Compare payload, signature and proof separately. Vary signing time as a probe. Explain any mismatch before suggesting a change. Do not assume signatures must be byte-identical or safe to ignore.
- Compare planned and delivered versions and requests against the [unsigned control](../selective-publication-ideas.md#planned-and-delivered-versions). Verify retained files and completed uploads survive retry untouched. Check a missing signature, a wrong signature and a changed payload separately. Identify the first gate that notices each and whether an invalid release can be accepted. A successful consumer build alone cannot prove authenticity.

## Outcome and decision

RoB approved opt-in [signature verification](../work/TOOL-258-signed-delivery-evidence.md) and [retry after re-signing](../work/TOOL-259-signed-staging-retry.md). Trusted-key configuration and verification work replace a recurring manual audit. Recovery also removes dependence on Gradle retaining exact signing outputs. Both are delivery work. Until then, follow the [local procedure and stop conditions](../selective-publication-ideas.md#signed-selective-release). Unsigned defaults remain unchanged.

## Component map and evidence walkthrough

1. **Uniform baseline.** [Publication inventories](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) supply payload roles to [delivery verification](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt). Independent checks verified all 474 Central and 12 Portal pairs. Removing a signature still passed capture.
2. **Processor change.** The [stable loop](../selective-publication-ideas.md#stable-release-loop) selected the same five advances as the unsigned control. Direct and resumed deliveries had identical proofs despite different signatures for all 18 new Central payloads.
3. **Interruption and replay.** [Candidate reuse](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt) preserved the completed JVM upload with intact inputs. Re-signing unchanged payloads changed five signature hashes and prevented reuse. Unchanged replay made zero uploads. A missing or mismatched retained signature passed planning and delivery, while changing the JAR failed planning. [Local measurements](../selective-publication-ideas.md#what-the-checks-established) cover simulated destinations only.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations after [TOOL-254](TOOL-254-testmints-selective-release-rehearsal.md). Its partial staging retry succeeded with signing omitted.
- 2026-12-22 — Reused the grouped TestMints fixture with ordinary signing restored and a disposable key. Checked the [107-coordinate plan and delivered signatures](../selective-publication-ideas.md#what-the-checks-established). Direct and intact retry deliveries matched, and unchanged replay made no uploads. Regenerating signatures blocked reuse. Missing and incorrect retained signatures passed delivery. Asked RoB which workflow to support.
- 2026-12-22 — RoB accepted the recommendation in conversation. Both delivery cards are active. No change to hosted delivery or unsigned policy.
