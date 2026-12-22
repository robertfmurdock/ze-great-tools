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

1. Trace signing inputs and evidence through the existing [retry checks](../work_completed/TOOL-244-resume-selective-staging.md). Reproduce the sequence and isolate any divergence on this card.
2. Publish the signed procedure and limits in the [release notes](../selective-publication-ideas.md). State which files and keys must survive a retry and where a release owner must stop. Replay from the owner's starting point without investigator repairs.

## Decision before archive

Give a verdict for first delivery, interrupted retry and unchanged replay. Recommend retaining the current path only where valid signatures, selection and recovery hold together. For each gap identify the failing boundary and write a delivery card with the smallest discriminating regression check, including any manual signing or repair step the next owner would otherwise inherit. If the existing path suffices, link its verified steps and explain why no feature is needed. Ask RoB to choose the supported path with the tradeoffs and record the answer here before closing. Keep unanswered choices active.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations after [TOOL-254](../work_completed/TOOL-254-testmints-selective-release-rehearsal.md). Its partial staging retry succeeded with signing omitted.
