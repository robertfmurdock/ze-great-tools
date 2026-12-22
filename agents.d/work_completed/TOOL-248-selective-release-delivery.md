# TOOL-248 — Deliver the selected publications through release

**Work card protocol: 7**

## Goal

Let a Gradle release owner use an approved plan to distribute exactly the selected Maven publications and Gradle plugins and capture what each destination received.

Compatible v6 incubation under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow and component map

1. [Root selective publication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) binds the destination map to the planning receipt for included roots that configure first. Stable release with explicit selectiveDelivery uses the existing [staging and version checks](TOOL-246-root-selective-publication.md) before tag.
2. [Selective delivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) guards existing publication tasks. Require approval and completed root release. Match advancing owners, coordinates, versions and configured Maven file URLs. Check existing versions against staged bytes. Gate the producer's publishPlugins on a complete declaration set, Maven delivery and a separate Portal snapshot.
3. [Delivery evidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) checks each required destination against staging before root publish emits delivery.tsv. The draft consumes it alongside the [portable record](TOOL-243-selective-release-record.md). [Baseline verification](TOOL-247-verified-release-baseline.md) uses the same artifact selection and requires the record digest and matching destination hashes.

## Outcome and test walkthrough

[Local delivery guide](../../docs/fingerprint-plugin-bom.md#deliver-selected-publications-to-local-destinations) shows the opt-in and consumer policy. [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) exercises the packaged plugin.

- `library only delivery publishes just the changed Maven owner and provides verified draft assets` changes other. Only its Maven upload succeeds. Compare the delivered POM and draft record with staging and inspect both new Maven rows.
- `skipped release blocks approved delivery even when publish is a finalizer` skips the root task with approval present. No uploads or receipt. Existing ordinary release and snapshot cases remain independent.
- `plugin delivery waits for approval and retries only the failed Portal request before replay` changes the platform referenced by the plugin. Pause sends nothing. Rejection leaves the Maven JAR and marker without a receipt. A substituted JAR blocks retry without replacement. After restoration only Portal runs, replay uploads nothing, and the next plan retains everything from the draft pair.

No live uploads. File-backed Maven and simulated Portal and GitHub tasks leave hosted credentials, signing service behavior, Sonatype close/release, Portal review and visibility, and GitHub transfer unverified. [TOOL-249](../work/TOOL-249-selective-release-workflow.md) owns consumer policy integration and full rehearsal.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](../work/TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- A library edit initially published all three owners. Retain the caller's publication and signing tasks with execution guards. Aggregate onlyIf cannot gate dependencies. Independent review (~30s, tokens unavailable) exposed skipped release finalizers, unplanned builds and incomplete plugin declarations. Reproduced the skipped release and tightened all three guards. TestMints and Gradle review retained the real composite for task ordering, partial failure and cross-request evidence. A direct verifier cannot observe finalizer scheduling.
