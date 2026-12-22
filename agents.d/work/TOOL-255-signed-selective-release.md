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

## Plan

1. Await RoB's decision on supported signed delivery. [Local procedure and evidence](../selective-publication-ideas.md#signed-selective-release) cover direct delivery, interruption, regenerated signatures and unchanged replay.
2. Record the decision here and reconcile the proposed cards before archiving.

## Decision before archive

Recommend opt-in [signature verification](TOOL-258-signed-delivery-evidence.md) and [retry after re-signing](TOOL-259-signed-staging-retry.md). This adds trusted-key configuration and verification work but removes a repeated manual audit and dependence on Gradle retaining exact signing outputs. Verification alone still requires those outputs. Keeping today's path requires both an external audit and preserved outputs. No policy change approved.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations after [TOOL-254](../work_completed/TOOL-254-testmints-selective-release-rehearsal.md). Its partial staging retry succeeded with signing omitted.

- 2026-12-22 — Reused the grouped TestMints fixture with ordinary signing restored and a disposable key. Checked the [107-coordinate plan and delivered signatures](../selective-publication-ideas.md#what-the-checks-established). Direct and intact retry deliveries matched, and unchanged replay made no uploads. Regenerating signatures blocked reuse. Missing and incorrect retained signatures passed delivery. Asked RoB which workflow to support.
