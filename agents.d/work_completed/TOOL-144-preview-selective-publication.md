# TOOL-144 — Plan and preview a selective Maven release

**Work card protocol: 6**

## Goal

Let a maintainer run a read-only Gradle task before deployment to see which Tools publications would advance, which versions would be reused, why, and the estimated change in Central upload bytes. Keep release behavior unchanged.

## Flow

1. Supply a candidate stable version and the previous GitHub release assets locally or through the [workflow](../../.github/workflows/main.yml). Use the [release fingerprint assets](../work_completed/TOOL-146-release-fingerprint-assets.md) for comparable file changes and [release versions](../work_completed/TOOL-143-release-publication-versions.md) for the coordinates each consumer can request.
2. The Tools build applies the [baseline rules](../selective-publication-ideas.md#comparison-baseline). For full recovery, assign the fresh candidate version to every current Tools publication and record the reason in the plan and preview. Skip directly to plan validation and reporting. If retrieval remains uncertain, stop without an executable plan.
3. For selective planning, consume Fingerprint’s structured comparison at matching baseline versions. Separate changes caused solely by assigning the candidate version from changes requiring publication.
4. Starting with changed or new publications, follow multiplatform variant links, dependency references, marker POMs and BOM constraints. Repeat until all consumers that need updated references are included. Explain each decision with the changed file or dependency chain.
5. Validate the current publication graph and assigned versions in both modes. Report proposed versions, additions, removals, unresolved cases and projected payload bytes against a full release. Emit one machine-readable plan bound to the candidate version, inputs and baseline evidence, including confirmed absence. Record each coordinate’s assigned version, destination, action and reason. Render the preview from this plan. Both [local rehearsal](../work/TOOL-148-rehearse-selective-publication.md) and [deployment](../work/TOOL-145-selective-maven-release.md) consume it unchanged.

## Constraints and acceptance evidence

- This task alone decides what advances. Verify the preview agrees with the plan, identical inputs reproduce it, and an invalid current inventory or unresolved dependency blocks both modes.
- Exercise first release, a tag without a published release, a confirmed missing manifest, malformed assets, incompatible versions and an incomplete record. Verify each full plan retains nothing and explains why. Use the resulting release assets to plan selectively again.
- Simulate an outage, authentication failure, ambiguous 404 and interrupted transfer. Verify a successful retry uses the recovered baseline and persistent uncertainty yields no executable plan.
- Reproduce the [focused Work Cards and shared Git adapter edits](../work_completed/TOOL-137-central-publication-savings.md). Reconcile decisions and estimated bytes against locally generated files. State exclusions. The historical percentages are estimates, not targets.
- With identical plugin bytes and an updated runtime module, show the implementation and marker advancing. Show an unrelated module staying back. Include a BOM-only change, a no-change release and a removed dependency still referenced by a consumer.
- Use the versions declared in GitHub release assets without reconciling past deployments. No routine registry queries, signing, uploads or Tagger changes.

## Outcome

Run `PREVIOUS_ASSETS=/absolute/path ./gradlew -q previewPublication -Pversion=5.11.1 --candidate=5.11.2` with publication-fingerprints.tsv and publication-versions.tsv from 5.11.1. Local files are assumed fully transferred. For a first release use `-Pversion=0.0.0 --absence=first-release` with a fresh candidate. CI requests `--require-listing` and runs the preview as a nonblocking diagnostic for stable candidates. The existing release tasks do not consume it.

`build/publication-plan.tsv` starts with publication-plan-v1, candidate, comparison version, current manifest SHA-256, baseline evidence, mode/reason, projected and full Central bytes. Evidence identifies confirmed absence or the listing (local for trusted files) and, when compared, manifest, versions and comparison SHA-256 values in order. Rows give destination, name, assigned version, action and reason. A removal records the former version and requests no deletion.

## Execution log

- 2026-12-19 — The preview gives maintainers a way to inspect dependency effects and savings before enabling any publication changes.
- 2026-12-19 — The maintainer chose full publication at a fresh version to recover from a confirmed unusable baseline. The planner owns this decision. Retry or stop on uncertain retrieval to avoid spending Central quota unnecessarily.

- 2026-12-19 — Measured default Tools payloads on 87865b22 with this build logic. Held generated versions at 5.11.1 and proposed 5.11.2. Compared each TOOL-137 edit separately to a fresh baseline in the same detached checkout after nine Javadoc differences across worktrees. Summing manifest rows by selected coordinate independently reproduced the estimates below.
- 2026-12-19 — Used the existing version generator with the pause input set to false only in a disposable checkout to model a completed full release. The real pause yields unknown versions without a predecessor. No deployment, signing, registry reconciliation or change to the pause.

## Component map and test walkthrough

1. [Workflow](../../.github/workflows/main.yml) → [release evidence](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt). CI retries publication downloads, stages complete files and confirms absence through a successful listing. A temporary Gradle probe ran the workflow fragments with simulated 503, 401 and ambiguous 404 failures. The CI preview command produced no plan for each, then retained everything after a successful retry. No hosted run. [TestKit](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) covers missing listing in `failedReleaseLookupCannotAuthorizeFullRecovery` and a truncated advertised record in `interruptedTransferInvalidatesPreviousPlanUntilSuccessfulRetry`, including removal of stale output.
2. [Root wiring](../../build.gradle.kts) → [Fingerprint](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) → [planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt). Comparing at one version avoids selecting every POM for the candidate bump. `confirmedAbsenceAndUnusableRecordsAdvanceEveryDestinationWithReason` checks unpublished, missing manifest, wrong record header and future versions. First release, unsupported manifest and a deleted Central record row each advanced all 50 Central and six Portal entries locally. With complete recovery assets, two CI-style runs produced identical plans and zero selected bytes of 2,088,834.
3. [Current inventory](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) verifies generated descriptors against their digests and reads dependencies, constraints, variant links and marker references. `invalidCurrentDigestBlocksEvenFirstRelease` rejects a malformed current JAR digest. `removedRuntimeStillReferencedByPluginBlocksSelectiveAndFullPlans` requires the unresolved edge and absent output in both modes.
4. The planner follows references to a fixed point and renders one plan. `runtimeChangeAdvancesPluginAndMarkerButRetainsUnrelatedVersion` checks exact Central reasons, Portal action and retained version in the preview. The Work Cards edit advanced the three core publications, unchanged plugin and marker (477,095 of 2,088,930 bytes). The Git adapter edit also reached Digger, Tagger and tools-bom (27 coordinates, 1,513,466 of 2,088,889). Adding only a Work Cards core constraint selected just tools-bom (6,917 of 2,089,346). Estimates exclude version rewrite size, signatures, checksums, indexes, transport, retries and Portal payloads.

Whole-change review covered Gradle task wiring, Kotlin ownership and Testmints scenario sensitivity. A file-only filter missed unchanged consumers. Independent retrieval review led to checking all advertised transfers before absence recovery and limiting retries to publication assets (about 20 seconds, token count unavailable). Full recovery still validates current inputs. Actual mixed-version metadata and deployment remain with TOOL-148 and TOOL-145.
