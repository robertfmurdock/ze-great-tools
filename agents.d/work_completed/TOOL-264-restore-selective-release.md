# TOOL-264 — Restore selective release state on a clean runner

**Work card protocol: 7**

## Goal

Let a CI owner use protected storage to start the next plan or resume one approved staged attempt after losing the checkout. Ordinary [local replay](../../docs/fingerprint-plugin-bom.md#retry-after-gradle-signs-again) assumes intact paths and workspace state.

Incubate as a compatible opt-in for the [v6 transition](../work/TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. From signed uniform staging and independent file destinations run `captureUniformRelease`. Show how the owner saves the original stage and four assets before publication. Configure the protected location once. Keep credentials and signing keys out.
2. In a new checkout use the published tag, trusted configuration and storage through the packaged root workflow. Restore assigned versions and verify independent snapshots. Export comparison during stable verification and plan the processor change.
3. Preserve the approved attempt before tagging. Interrupt after staging. On a different runner recover the frozen candidate, aggregate pair, decision, plan, receipts and source SHA. Revalidate approval, paths, toolchain, inputs and remote ref before any effect. Reuse completed work. A normal new version calculation remains separate from explicit recovery.

## Constraints and acceptance evidence

- Use local Git, file destinations and simulated release assets. Remove the producer workspace. Run the documented restore under a different parent. Compare approved bytes and assignments, exercise missing push despite a matching local tag, and verify no duplicate tag or completed upload.
- Change the remote SHA, one retained file, signer, source input or approval independently. Missing protected evidence or a pause must also block publication. Never modify a stale receipt to pass its absolute-path check.
- Complete local delivery, then plan Minspy from the mixed tag with both plugin versions retained. Document storage layout, retention, cleanup and request counts. No copying hidden Gradle state by hand.

## Outcome

Use the [protected file rehearsal](../../docs/fingerprint-plugin-bom.md#recover-an-approved-stage-in-a-different-checkout). Move the checkout freely. Mount the original stage, independent snapshots, attempt store and local origin at fixed paths. The release owner protects the approval, serializes writers and supplies current authorization. No hosted adoption or default switch. [Integrated verification](../work/TOOL-268-hosted-selective-verification.md) covers the downstream adapters.

## Execution log

- The ordinary receipt binds absolute checkout paths. Protected planning records checkout-relative names from the outset and pins external paths. Rewriting a receipt on restore would lose the original source comparison. The mounted Maven repository preserves the signed bytes directly, avoiding a second archive of every retained version.
- The packaged rehearsal used a signed sample composite, simulated published assets and local Git. A disposable extension changed the platform used by one plugin (processor role), delivered 2 and planned a Minspy constraint change in another project at 3 from a third checkout. The implementation assignments stayed at 2 and 1. These are sample coordinates, not a TestMints release. Paused and absent approval, deleted approval, changed keyring, aggregate, source, retained POM and a remote ref pointing to another object each failed without an upload. The extended scenario took 16.6 s.
- Independent review caught ordinary Tagger's configurable push target and GitHub finalizers. Protected release now bypasses both, checks the frozen SHA and origin at the effect and pushes one ref. Review also flagged stale workspace proof. The signed replay regression test caught late invalidation, so the original cleanup order remains. No reviewer token or precise elapsed measurement available.

## Component map and test walkthrough

1. [Capture and export](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) reuse signed delivery verification and published comparison lookup. The temporary packaged scenario in [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt), `clean runner restores signed stage and pushes a matching local tag once before delivery`, captured signed uniform files, uses a simulated gh reader and supplies the verification pair and its receipt. The snapshots are separate fixture directories seeded with the uniform bytes. This does not establish hosted provenance.
2. [Root wiring](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) binds the plan to the checkout, builds, destinations and toolchain. After the included builds stage, [SelectiveAttempt](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveAttempt.kt) saves selected evidence and hashes the staged files. The test removes the producer and environment. A clone under another parent restores the pair byte for byte and skips all three staged publications. An absolute checkout dependency or a lost candidate receipt would break replay.
3. Release repeats validation before reconciling the local origin. The matching local tag initially has no remote counterpart. The test checks the remote SHA and only tag, empty alternate remote, exact four delivery tasks, ten candidate proof rows and zero replay uploads. `signed replay rejects staged signature edits, changed producer payloads and an unauthorized signer` checks producer re-signing through the shared staging guard. `signed delivery requires a trusted signature on the retained plugin jar before replay` also verifies a missing staged marker signature clears stale workspace proof.

## Review

RoB chose a focused regression test and card evidence for the packaged rehearsal. The packaged case took 14.8 s in a 62.9 s suite and 25.8 s in a later loaded run. After restoring proof invalidation, the packaged case and the retained-signature case both passed. Removed the temporary TestKit extension.

[PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt) — `fresh checkout recovers approved files and pushes only the missing candidate tag` exercises the same store and local Git directly. TestMints review kept real file loss, a local tag absent remotely and an unrelated tag. It compares the restored file map and checks the first and repeated remote ref, so retry cannot hide a missed push. The initial focused run took 1.39 s including local Git processes. No nested Gradle builds or key generation. It does not retest task wiring or signatures.

Reviewed the complete changes for decision ownership, Gradle task ordering, compatibility and evidence. Restricted saved receipts to advancing coordinates. Only protected attempts use portable source paths. The restore request is separate because included builds read their assignments during configuration. IDEA formatting and inspections passed on the guide.
