# TOOL-265 — Deliver and resume selected Central publications

**Work card protocol: 7**

## Goal

Let a release owner submit approved signed Maven publications through the packaged Gradle workflow and recover a partial deployment. The [current guard](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) skips HTTPS uploads.

Incubate as a compatible opt-in for the [v6 transition](../work/TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure an opt-in Central destination on a Maven-only composite. From `planSelectivePublication` run approved `release`. Submit only the frozen advances, grouped by build, using the existing Sonatype authority. Keep ordinary bulk tasks and close finalizers out of that path.
2. Persist intent and repository or deployment identity to a caller-owned durable location before proceeding between effects. Use `resumeSelectiveCentral` as the explicit resume operation that reconciles each group with the service after runner loss.
3. Read assigned payloads and signatures independently from the public repository into a fresh snapshot. Allow downstream work only after all groups and retained versions verify.

## Constraints and acceptance evidence

- Exercise the production adapter against local service endpoints from a packaged consumer. One library group completes and feeds the next plan. For two groups complete one, interrupt the other and resume without resending the first. Compare submitted files and counts with the approved set.
- Lose replies at initialization, upload, close and release. Recover uniquely attributable progress. Ambiguous identity, failed validation, conflict or delayed public reads cannot trigger blind resubmission or proof. Show the evidence needed to continue after each stop. Pause sends zero writes including initialization and close.
- Use ordinary signed local stage and a persistent directory for independent delivery. A status interpreter alone cannot satisfy this card.

## Outcome

[Signed Maven-only Central delivery](../../docs/fingerprint-plugin-bom.md#deliver-a-signed-maven-only-composite-to-central) is available for packaged local rehearsal. [Integrated verification](../work/TOOL-268-hosted-selective-verification.md) and the [hosted assessment](../selective-publication-ideas.md#hosted-acceptance-at-adoption) own broader adoption evidence. No hosted writes or endpoint change.

## Execution log

- 2026-12-22 — Kept the existing Nexus compatibility authority. Checked the Nexus 2.0.0 client source and Sonatype's compatibility documentation and OpenAPI. Profile discovery uses an exact random attempt description and requires one match. Repository ID, stable state and individual upload evidence govern progress. A staging GET at the upload URL is a conditional recovery probe. The public contract does not guarantee that read or indefinite repository availability. Unsupported reads, disappearing repositories and uncertain transitions stop for owner reconciliation. No Portal deployment ID is inferred.
- The first packaged consumer sent no requests. Adding the ordinary publish finalizer then exposed unplanned initialization on pause. Removed that branch and gated GitHub creation as well as upload. Independent review (about one minute, token count unavailable) changed finalizer handling, receipt revalidation and rechecking all earlier PUTs on an open repository. Rechecked the combined diff with Testmints, Gradle task guidance and code style. IDEA formatting and inspections were clean on the guide. The two packaged tests share the signed composite setup and combine failure stops into one recovery sequence. A focused run took 12.2 s including startup. A direct state test would miss finalizers, dropped connections and fresh invocation recovery.

## Component map and test walkthrough

Both examples in [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) load the plugin JAR. [LocalCentral](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/LocalCentral.kt) separates staging from public files, requires dummy credentials only on staging and drops replies after applying writes.

1. **Plan and release.** [RootSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) binds Central settings to the receipt. [CentralDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralDelivery.kt) replaces bulk finalization and checks approval and release completion. In `central delivers only signed library advances and the next plan retains them`, one changed platform produces exactly eight PUTs with staged bytes, one start, close and promotion.
2. **Submit and resume.** [CentralGroup](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralGroup.kt) persists intents before [CentralService](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralService.kt) issues requests. In `central resumes the second build after lost replies without repeating writes`, pause has empty write lists. Changing the referenced platform advances both builds. A new runner with only build configuration, keyring and mounted journal recovers initialization, upload, close and promotion on the second group. Duplicate identity, changed staging bytes and failed validation block progress without proof. Exact transition and upload lists catch duplicates.
3. **Public verification.** CentralDelivery downloads all assigned payloads and signatures afresh for [DeliveryEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt). The second scenario withholds a retained file and checks that proof stays absent until recovery. The first checks read paths and replans from the saved evidence, retaining all three coordinates.
