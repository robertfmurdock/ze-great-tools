# TOOL-260 — Keep the verified aggregate through selective delivery

**Work card protocol: 7**

## Goal

Give the TestMints release owner a repeatable comparison after mixed delivery. Proposed owner is the TestMints release build maintainer.

## Flow

Capture the uniform candidate digest and log during verification. Carry that immutable pair through plan and release to the matching draft with the selective record and proof. Compare at the published tag from a fresh checkout.

## Constraints and acceptance evidence

Reproduce the 1.2.4 same-path mismatch and the moved-path control below. Verify both attached files after mixed release, reject missing or stale inputs, preserve snapshot and pause behavior. Require equality at the same path, visible real differences at B and a five-advance processor plan at A. Run the mixed consumer and force unchanged replay with zero uploads.

## Outcome

The [TestMints root build example](../../docs/fingerprint-plugin-bom.md#keep-the-verified-aggregate-for-the-next-comparison) carries the verified pair through local delivery. RoB owns adoption. No TestMints checkout changes, hosted publication or new plugin API.

## Component map and defect escape

- Verification → [exportSelectiveComparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt). The example adds assemble and check prerequisites, consumes the aggregate task's two output providers and declares separate candidate outputs. It exports the candidate and both file hashes to the next steps. Export always runs because the environment belongs to this job.
- Plan → approved release. Check the pair against the requested candidate at planning, then the root version during release configuration. Use plain saved files across requests. A producer dependency here could recapture mixed bytes.
- Draft → fresh checkout. [Selective delivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) supplies proof after publish. Recheck the pair at Tagger validation and sync the same four assets locally. Comparing publication inventories alone missed changes in aggregate filenames and generated plugin requests. Compare the actual draft digest and manifest at the tag.

## Test walkthrough

- Repeated the [two-path rehearsal](../selective-publication-ideas.md#fresh-runners-and-checkout-paths) with the original absolute-path compiler settings and the TOOL-261 plugin. Unedited 1.2.4 failed against mixed e6fbb8f3 at both A (ed20491a) and B (4cc7388a).
- With the processor edit, verification at A saved 66ceba39 for 1.2.5. Planning at 1.2.3 advanced the processor pair, Action plugin pair and umbrella. Removing the digest, substituting the 1.2.4 log and changing the receipt tag each stopped approved release before uploads. Paused release staged five with no promotion, proof or draft. Snapshot release dry-run kept the live aggregate without export, selective staging or simulated draft.
- Approved retry ran aggregateFingerprints alongside release. Live digest changed to 1b84a299. Five local Central uploads and Action alone on simulated Portal. Tagger validated four files. Compared both draft files byte for byte with verification and record and proof with delivery outputs. Fresh A compareAggregateFingerprints matched and the manifest was identical. Fresh B rejected the same verified digest (5226ecc4). Comparing sorted logs exposed 88 KLIB and ten classpath changes.
- Independent verifyMixed resolved Action and processor at 1.2.5, Mint Logs plugin at 1.2.4 and retained libraries at 1.2.3, compiled generated dispatcher code and produced both JS hooks. Forced 1.2.6 retained 107 with zero staging, Central or Portal uploads. Checked both record hashes against proof and all 486 destination hashes per tag.
- Reviewed the Gradle graph, failure paths, draft file selection and replay. Added a proof guard to the simulator. The changed script invalidated the old plan. Repeated export, plan and release and compared all four replay assets byte for byte. Full verification graph dry-run included check before export. Executed captures excluded check, so these runs establish the handoff only. No hosted services, signing, actual tag or full TestMints suite.

## Execution log

- 2026-12-22 — Proposed from the [two-path TestMints rehearsal](../selective-publication-ideas.md#fresh-runners-and-checkout-paths). RoB owns adoption.
- 2026-12-22 — Exercised the consumer build declaration in disposable TestMints roots and published the example in the existing local rehearsal guide. No extra Gradle request or maintained simulator required.
